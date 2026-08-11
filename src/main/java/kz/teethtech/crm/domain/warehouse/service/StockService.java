package kz.teethtech.crm.domain.warehouse.service;

import kz.teethtech.crm.domain.warehouse.annotation.RequiresWarehouseUnlocked;
import kz.teethtech.crm.domain.warehouse.dto.StockItemDto;
import kz.teethtech.crm.domain.warehouse.dto.StockMovementDto;
import kz.teethtech.crm.domain.warehouse.dto.StockOverviewDto;
import kz.teethtech.crm.domain.warehouse.entity.Nomenclature;
import kz.teethtech.crm.domain.warehouse.entity.StockBalance;
import kz.teethtech.crm.domain.warehouse.entity.StockMovement;
import kz.teethtech.crm.domain.warehouse.entity.StockMovementTypeRule;
import kz.teethtech.crm.domain.warehouse.entity.StockLevelRule;
import kz.teethtech.crm.domain.warehouse.exception.InsufficientStockException;
import kz.teethtech.crm.domain.warehouse.exception.NomenclatureNotFoundException;
import kz.teethtech.crm.domain.warehouse.exception.StockOperationLockTimeoutException;
import kz.teethtech.crm.domain.warehouse.repository.NomenclatureRepository;
import kz.teethtech.crm.domain.warehouse.repository.StockBalanceRepository;
import kz.teethtech.crm.domain.warehouse.repository.StockMovementRepository;
import kz.teethtech.crm.domain.warehouse.repository.StockLotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class StockService {

    private final NomenclatureRepository nomenclatureRepository;
    private final StockBalanceRepository stockBalanceRepository;
    private final StockMovementRepository stockMovementRepository;
    private final kz.teethtech.crm.domain.warehouse.repository.StockMovementTypeRuleRepository movementTypeRuleRepository;
    private final kz.teethtech.crm.domain.warehouse.repository.StockLevelRuleRepository stockLevelRuleRepository;
    private final StockLotRepository stockLotRepository;
    private final WarehouseLockStatusService warehouseLockStatusService;

    /**
     * Высокопроизводительный обзор склада (Дашборд).
     * Избавлен от N+1. На 100К записей используем пагинацию/ограничение,
     * либо вычитку плоских DTO за один JOIN.
     */
    @Transactional(readOnly = true)
    public StockOverviewDto getOverview() {
        // Вытягиваем агрегированные данные ОДНИМ запросом (используем ранее созданный метод репозитория)
        // Для дашборда верхнего уровня имеет смысл ограничить выборку или запрашивать порциями.
        // Но если нужен полный подсчет критических позиций — СУБД должна делать это сама, а не Java в цикле.

        List<StockLevelRule> levelRules = stockLevelRuleRepository.findAllByActiveTrueOrderBySortOrderAsc();
        List<StockItemDto> items = stockBalanceRepository.findAllStockItemsSummary().stream()
                .map(item -> new StockItemDto(item.nomenclatureId(), item.name(), item.unit(),
                        item.currentQuantity(), item.minStockLevel(), resolveLevel(item, levelRules).getCode()))
                .toList();

        long lowCount = items.stream()
                .filter(item -> levelRules.stream().anyMatch(rule -> rule.getCode().equals(item.statusCode()) && rule.isCountsAsLow()))
                .count();

        return new StockOverviewDto(items.size(), lowCount, items);
    }

    /**
     * Получение последних движений по складу.
     */
    @Transactional(readOnly = true)
    public List<StockMovementDto> getRecentMovements(int limit) {
        return stockMovementRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, limit)).stream()
                .map(m -> new StockMovementDto(
                        m.getId(), m.getNomenclature().getName(), m.getMovementType().getCode(),
                        m.getQuantity(), m.getReason(), m.getCreatedAt()))
                .toList();
    }

    /**
     * Списание материала со склада. Идемпотентно по referenceId.
     */
    @RequiresWarehouseUnlocked
    @Transactional
    public void writeOff(UUID nomenclatureId, BigDecimal quantity, String referenceType, UUID referenceId) {
        writeOffWithNormBreakdown(nomenclatureId, quantity, quantity, BigDecimal.ZERO, referenceType, referenceId);
    }

    /** Списание с сохранением нормативной части и технологических потерь. */
    @RequiresWarehouseUnlocked
    @Transactional
    public void writeOffWithNormBreakdown(UUID nomenclatureId, BigDecimal quantity,
                                          BigDecimal standardQuantity, BigDecimal wasteQuantity,
                                          String referenceType, UUID referenceId) {
        warehouseLockStatusService.lockAndAssertUnlocked();
        if (quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Списываемое количество должно быть положительным");
        }

        StockMovementTypeRule movementType = decreaseType();
        if (stockMovementRepository.existsByNomenclatureIdAndReferenceTypeAndReferenceIdAndMovementType(
                nomenclatureId, referenceType, referenceId, movementType)) {
            log.info("Списание уже выполнено ранее: referenceType={} referenceId={} — пропуск (идемпотентность)",
                    referenceType, referenceId);
            return;
        }

        Nomenclature nomenclature = nomenclatureRepository.findById(nomenclatureId)
                .orElseThrow(() -> new NomenclatureNotFoundException(nomenclatureId));

        StockBalance balance = lockBalance(nomenclature);

        if (balance.getQuantity().compareTo(quantity) < 0) {
            throw new InsufficientStockException(nomenclature.getName(), balance.getQuantity(), quantity);
        }

        balance.setQuantity(balance.getQuantity().subtract(quantity));
        balance.setUpdatedAt(ZonedDateTime.now());
        stockBalanceRepository.save(balance);

        ConsumptionCost cost = consumeLotsFefo(nomenclatureId, standardQuantity, wasteQuantity);

        recordMovement(nomenclature, movementType, quantity,
                "Списание: " + referenceType, referenceType, referenceId, balance.getQuantity(), cost.total(),
                standardQuantity, wasteQuantity, cost.standard(), cost.waste());
    }

    /**
     * Возврат материала на склад. Идемпотентен.
     */
    @RequiresWarehouseUnlocked
    @Transactional
    public void returnToStock(UUID nomenclatureId, BigDecimal quantity, String referenceType, UUID referenceId) {
        warehouseLockStatusService.lockAndAssertUnlocked();
        if (quantity.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }

        StockMovementTypeRule movementType = increaseType();
        if (stockMovementRepository.existsByNomenclatureIdAndReferenceTypeAndReferenceIdAndMovementType(
                nomenclatureId, referenceType, referenceId, movementType)) {
            log.info("Возврат уже выполнен ранее: referenceType={} referenceId={} — пропуск", referenceType, referenceId);
            return;
        }

        Nomenclature nomenclature = nomenclatureRepository.findById(nomenclatureId)
                .orElseThrow(() -> new NomenclatureNotFoundException(nomenclatureId));

        StockBalance balance = lockBalance(nomenclature);
        balance.setQuantity(balance.getQuantity().add(quantity));
        balance.setUpdatedAt(ZonedDateTime.now());
        stockBalanceRepository.save(balance);

        recordMovement(nomenclature, movementType, quantity,
                "Возврат: " + referenceType, referenceType, referenceId, balance.getQuantity(), BigDecimal.ZERO,
                quantity, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    /**
     * Ручной приход товара на склад.
     */
    @RequiresWarehouseUnlocked
    @Transactional
    public void receive(UUID nomenclatureId, BigDecimal quantity, String reason, UUID referenceId) {
        receive(nomenclatureId, quantity, reason, "MANUAL", referenceId);
    }

    @RequiresWarehouseUnlocked
    @Transactional
    public void receive(UUID nomenclatureId, BigDecimal quantity, String reason,
                        String referenceType, UUID referenceId) {
        receive(nomenclatureId, quantity, reason, referenceType, referenceId, BigDecimal.ZERO);
    }

    @RequiresWarehouseUnlocked
    @Transactional
    public void receive(UUID nomenclatureId, BigDecimal quantity, String reason,
                        String referenceType, UUID referenceId, BigDecimal unitCost) {
        warehouseLockStatusService.lockAndAssertUnlocked();
        if (quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Приходуемое количество должно быть положительным");
        }

        Nomenclature nomenclature = nomenclatureRepository.findById(nomenclatureId)
                .orElseThrow(() -> new NomenclatureNotFoundException(nomenclatureId));

        StockBalance balance = lockBalance(nomenclature);
        balance.setQuantity(balance.getQuantity().add(quantity));
        balance.setUpdatedAt(ZonedDateTime.now());
        stockBalanceRepository.save(balance);

        BigDecimal acquisitionCost = quantity.multiply(unitCost != null ? unitCost : BigDecimal.ZERO);
        recordMovement(nomenclature, increaseType(), quantity,
                reason, referenceType, referenceId, balance.getQuantity(), acquisitionCost,
                quantity, BigDecimal.ZERO, acquisitionCost, BigDecimal.ZERO);
    }

    /**
     * ПАКЕТНАЯ КОРРЕКТИРОВКА ОСТАТКОВ (Вызывается при завершении инвентаризации).
     * Выполняет обновление всех 100К+ позиций за два быстрых нативных SQL-запроса.
     */
    @Transactional
    public void applyInventoryAdjustments(UUID inventoryCheckId) {
        ZonedDateTime now = ZonedDateTime.now();

        // 1. Для новых позиций создаём отсутствующие строки баланса.
        stockBalanceRepository.bulkInsertMissingBalancesForInventory(inventoryCheckId, now);

        // 2. Массово обновляем текущие остатки в t_stock_balance значениями из инвентаризации
        stockBalanceRepository.bulkUpdateBalancesFromInventory(inventoryCheckId, now);

        // 3. Массово генерируем записи о движении запасов (t_stock_movement) для позиций, где была разница
        stockMovementRepository.bulkRecordInventoryMovements(inventoryCheckId, now);

        log.info("Пакетная корректировка остатков по инвентаризации {} успешно завершена.", inventoryCheckId);
    }

    @Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
    public BigDecimal getCurrentBalance(UUID nomenclatureId) {
        return stockBalanceRepository.findByNomenclatureId(nomenclatureId)
                .map(StockBalance::getQuantity)
                .orElse(BigDecimal.ZERO);
    }

    /** Блокирует строку остатка, чтобы параллельные заказы не зарезервировали один запас. */
    @Transactional
    public BigDecimal lockAndGetCurrentBalance(UUID nomenclatureId) {
        Nomenclature nomenclature = nomenclatureRepository.findById(nomenclatureId)
                .orElseThrow(() -> new NomenclatureNotFoundException(nomenclatureId));
        return lockBalance(nomenclature).getQuantity();
    }

    private StockBalance lockBalance(Nomenclature nomenclature) {
        try {
            return stockBalanceRepository.findByNomenclatureIdForUpdate(nomenclature.getId())
                    .orElseGet(() -> {
                        StockBalance fresh = new StockBalance();
                        fresh.setNomenclature(nomenclature);
                        fresh.setQuantity(BigDecimal.ZERO);
                        fresh.setCreatedAt(ZonedDateTime.now());
                        fresh.setUpdatedAt(ZonedDateTime.now());
                        return stockBalanceRepository.save(fresh);
                    });
        } catch (PessimisticLockingFailureException e) {
            throw new StockOperationLockTimeoutException(nomenclature.getName());
        }
    }

    private void recordMovement(Nomenclature nomenclature, StockMovementTypeRule type, BigDecimal quantity,
                                String reason, String referenceType, UUID referenceId, BigDecimal balanceAfter,
                                BigDecimal totalCost, BigDecimal standardQuantity, BigDecimal wasteQuantity,
                                BigDecimal standardCost, BigDecimal wasteCost) {
        StockMovement movement = new StockMovement();
        movement.setNomenclature(nomenclature);
        movement.setMovementType(type);
        movement.setQuantity(quantity);
        movement.setReason(reason);
        movement.setReferenceType(referenceType);
        movement.setReferenceId(referenceId);
        movement.setBalanceAfter(balanceAfter);
        movement.setTotalCost(totalCost);
        movement.setStandardQuantity(standardQuantity);
        movement.setWasteQuantity(wasteQuantity);
        movement.setStandardCost(standardCost);
        movement.setWasteCost(wasteCost);
        movement.setCreatedAt(ZonedDateTime.now());
        movement.setUpdatedAt(ZonedDateTime.now());
        stockMovementRepository.save(movement);
    }

    private StockMovementTypeRule increaseType() {
        return movementTypeRuleRepository.findByIncreasesStockTrueAndActiveTrue()
                .orElseThrow(() -> new IllegalStateException("Не настроен тип движения, увеличивающий остаток"));
    }

    /** Сначала расходуются партии с ближайшим сроком годности; остаток может относиться к старым запасам без партий. */
    private ConsumptionCost consumeLotsFefo(UUID nomenclatureId, BigDecimal standardQuantity,
                                             BigDecimal wasteQuantity) {
        BigDecimal standardRemaining = standardQuantity;
        BigDecimal wasteRemaining = wasteQuantity;
        BigDecimal standardCost = BigDecimal.ZERO;
        BigDecimal wasteCost = BigDecimal.ZERO;
        for (var lot : stockLotRepository.lockAvailableFefo(nomenclatureId, BigDecimal.ZERO)) {
            if (standardRemaining.signum() == 0 && wasteRemaining.signum() == 0) break;
            BigDecimal lotAvailable = lot.getRemainingQuantity();
            BigDecimal standardConsumed = lotAvailable.min(standardRemaining);
            standardRemaining = standardRemaining.subtract(standardConsumed);
            lotAvailable = lotAvailable.subtract(standardConsumed);
            standardCost = standardCost.add(standardConsumed.multiply(lot.getUnitCost()));

            BigDecimal wasteConsumed = lotAvailable.min(wasteRemaining);
            wasteRemaining = wasteRemaining.subtract(wasteConsumed);
            wasteCost = wasteCost.add(wasteConsumed.multiply(lot.getUnitCost()));
            lot.setRemainingQuantity(lotAvailable.subtract(wasteConsumed));
        }
        // Остатки, заведённые до партионного учёта, не имеют достоверной цены.
        // Их стоимость сознательно равна нулю, вместо подстановки текущей цены закупки.
        return new ConsumptionCost(standardCost, wasteCost);
    }

    private record ConsumptionCost(BigDecimal standard, BigDecimal waste) {
        private BigDecimal total() {
            return standard.add(waste);
        }
    }

    private StockMovementTypeRule decreaseType() {
        return movementTypeRuleRepository.findByDecreasesStockTrueAndActiveTrue()
                .orElseThrow(() -> new IllegalStateException("Не настроен тип движения, уменьшающий остаток"));
    }

    private StockLevelRule resolveLevel(StockItemDto item, List<StockLevelRule> rules) {
        if (rules.isEmpty()) throw new IllegalStateException("Не настроены уровни складских остатков");
        BigDecimal minimum = item.minStockLevel();
        BigDecimal ratio = minimum == null || minimum.signum() <= 0
                ? BigDecimal.ONE
                : (item.currentQuantity() != null ? item.currentQuantity() : BigDecimal.ZERO)
                    .divide(minimum, 4, java.math.RoundingMode.HALF_UP);
        return rules.stream()
                .filter(rule -> ratio.compareTo(rule.getMinRatio()) >= 0)
                .filter(rule -> rule.getMaxRatio() == null || ratio.compareTo(rule.getMaxRatio()) < 0)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Для коэффициента остатка " + ratio + " не найдено правило"));
    }
}

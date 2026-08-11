package kz.teethtech.crm.domain.warehouse.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import kz.teethtech.crm.domain.warehouse.entity.*;
import kz.teethtech.crm.domain.warehouse.repository.*;
import kz.teethtech.crm.domain.order.entity.Order;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class StockReserveService {

    private final NomenclatureConsumptionNormRepository normRepository;
    private final StockReserveRepository stockReserveRepository;
    private final StockService stockService;
    private final WarehouseLockStatusService warehouseLockStatusService;
    private final TaskMaterialPlanRepository materialPlans;
    private final NomenclatureRepository nomenclatures;

    @Transactional
    public void reserveForOrder(Order order) {
        warehouseLockStatusService.lockAndAssertUnlocked();
        log.info("Расчет резервов материалов для ордера №{}", order.getOrderNumber());

        for (OrderTask task : order.getTasks()) {
            reserveForTask(task, order);
        }
    }

    @Transactional
    public void reserveForTask(OrderTask task) {
        warehouseLockStatusService.lockAndAssertUnlocked();
        reserveForTask(task, task.getOrder());
    }

    private void reserveForTask(OrderTask task, Order order) {
        if (task.getMaterials() == null || task.getMaterials().isEmpty()) {
            throw new IllegalStateException("У производственной задачи не выбраны материалы");
        }
        Set<UUID> materialIds = task.getMaterials().stream().map(m -> m.getId()).collect(Collectors.toSet());
        var norms = normRepository.findAllByWorkTypeIdAndMaterialIdInOrderByNomenclatureId(
                task.getWorkType().getId(), materialIds);
        Map<UUID, List<NomenclatureConsumptionNorm>> normsByMaterial = norms.stream()
                .collect(Collectors.groupingBy(NomenclatureConsumptionNorm::getMaterialId));
        Map<UUID, QuantityBreakdown> totals = new LinkedHashMap<>();

        for (var material : task.getMaterials()) {
            List<NomenclatureConsumptionNorm> materialNorms = normsByMaterial.getOrDefault(material.getId(), List.of());
            if (materialNorms.isEmpty()) {
                if (material.getNomenclature() != null) {
                    merge(totals, material.getNomenclature().getId(),
                            BigDecimal.valueOf(task.getQuantity()), BigDecimal.ZERO);
                }
                continue;
            }
            for (var norm : materialNorms) {
                BigDecimal standard = norm.getNormQuantity().multiply(BigDecimal.valueOf(task.getQuantity()));
                BigDecimal waste = standard.multiply(zeroIfNull(norm.getWastePercent()))
                        .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
                merge(totals, norm.getNomenclatureId(), standard, waste);
            }
        }
        totals.forEach((nomenclatureId, quantity) ->
                reserve(task, order, nomenclatureId, quantity.standard(), quantity.waste()));
    }

    private void merge(Map<UUID, QuantityBreakdown> totals, UUID nomenclatureId,
                       BigDecimal standard, BigDecimal waste) {
        totals.merge(nomenclatureId, new QuantityBreakdown(standard, waste), QuantityBreakdown::add);
    }

    private record QuantityBreakdown(BigDecimal standard, BigDecimal waste) {
        private QuantityBreakdown add(QuantityBreakdown other) {
            return new QuantityBreakdown(standard.add(other.standard), waste.add(other.waste));
        }
    }

    @Transactional
    public void replaceReserveForTask(OrderTask task) {
        stockReserveRepository.deleteByOrderTaskId(task.getId());
        materialPlans.deleteByOrderTask_Id(task.getId());
        reserveForTask(task);
    }

    @Transactional
    public void releaseReserveForTask(UUID taskId) {
        stockReserveRepository.deleteByOrderTaskId(taskId);
        materialPlans.deleteByOrderTask_Id(taskId);
    }

    private void reserve(OrderTask task, Order order, UUID nomenclatureId,
                         BigDecimal standardQuantity, BigDecimal wasteQuantity) {
            BigDecimal quantityToReserve = standardQuantity.add(wasteQuantity);

            BigDecimal physicalBalance = stockService.lockAndGetCurrentBalance(nomenclatureId);
            BigDecimal alreadyReserved = stockReserveRepository.getTotalReservedQuantity(nomenclatureId);
            BigDecimal available = physicalBalance.subtract(alreadyReserved);
            if (available.compareTo(quantityToReserve) < 0) {
                throw new kz.teethtech.crm.domain.warehouse.exception.InsufficientStockException(
                        "ID " + nomenclatureId, available.max(BigDecimal.ZERO), quantityToReserve);
            }

            StockReserve reserve = new StockReserve();
            reserve.setOrderId(order.getId());
            reserve.setOrderTaskId(task.getId());
            reserve.setNomenclatureId(nomenclatureId);
            reserve.setReservedQuantity(quantityToReserve);
            reserve.setStandardQuantity(standardQuantity);
            reserve.setWasteQuantity(wasteQuantity);
            stockReserveRepository.save(reserve);

            TaskMaterialPlan plan = new TaskMaterialPlan();
            plan.setOrderTask(task);
            plan.setNomenclature(nomenclatures.getReferenceById(nomenclatureId));
            plan.setStandardQuantity(standardQuantity);
            plan.setWasteQuantity(wasteQuantity);
            plan.setPlannedQuantity(quantityToReserve);
            materialPlans.save(plan);
            log.debug("Зарезервировано {} ед. (норма {}, потери {}) номенклатуры {} под задачу {}",
                    quantityToReserve, standardQuantity, wasteQuantity, nomenclatureId, task.getId());
    }

    @Transactional
    public void executeWriteOffAndReleaseReserve(UUID orderId) {
        List<StockReserve> reserves = stockReserveRepository.findByOrderId(orderId);
        log.info("Закрытие ордера {}: снимается {} остаточных резервов; списания уже выполнены по задачам",
                orderId, reserves.size());
        stockReserveRepository.deleteByOrderId(orderId);
        log.info("Резервы для ордера {} успешно сняты.", orderId);
    }

    @Transactional
    public void cancelReserve(UUID orderId) {
        log.info("Отмена и удаление резервов материалов для ордера {}", orderId);
        stockReserveRepository.deleteByOrderId(orderId);
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }
}

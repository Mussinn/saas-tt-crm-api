package kz.teethtech.crm.domain.warehouse.service;

import kz.teethtech.crm.domain.warehouse.dto.InventoryCheckDto;
import kz.teethtech.crm.domain.warehouse.dto.InventoryCheckItemDto;
import kz.teethtech.crm.domain.warehouse.entity.InventoryCheck;
import kz.teethtech.crm.domain.warehouse.entity.InventoryStatusRule;
import kz.teethtech.crm.domain.warehouse.exception.InvalidInventoryStatusException;
import kz.teethtech.crm.domain.warehouse.exception.InventoryAlreadyInProgressException;
import kz.teethtech.crm.domain.warehouse.exception.InventoryCheckNotFoundException;
import kz.teethtech.crm.domain.warehouse.repository.InventoryCheckItemRepository;
import kz.teethtech.crm.domain.warehouse.repository.InventoryCheckRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InventoryCheckService {

    private final InventoryCheckRepository inventoryCheckRepository;
    private final InventoryCheckItemRepository inventoryCheckItemRepository;
    private final StockService stockService;
    private final WarehouseLockStatusService warehouseLockStatusService;
    private final kz.teethtech.crm.domain.warehouse.repository.InventoryStatusRuleRepository statusRuleRepository;

    @Transactional
    public InventoryCheckDto createDraft(UUID createdByUserId, String comment) {
        if (inventoryCheckRepository.existsByStatusLocksWarehouseTrue()) {
            throw new InventoryAlreadyInProgressException();
        }

        ZonedDateTime now = ZonedDateTime.now();
        InventoryCheck check = new InventoryCheck();
        check.setStatus(statusRuleRepository.findByInitialTrueAndActiveTrue()
                .orElseThrow(() -> new IllegalStateException("Не настроен начальный статус инвентаризации")));
        check.setCreatedByUserId(createdByUserId);
        check.setComment(comment);
        check.setCreatedAt(now);
        check.setUpdatedAt(now);

        InventoryCheck saved = inventoryCheckRepository.save(check);

        // 2. База данных сама делает LEFT JOIN номенклатуры и баланса и мгновенно создает айтемы
        inventoryCheckItemRepository.bulkInsertItemsForCheck(saved.getId());

        return toShortDto(saved);
    }

    @Transactional(readOnly = true)
    public InventoryCheckDto getById(UUID id) {
        return toShortDto(getOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<InventoryCheckDto> getAll(String status) {
        List<InventoryCheck> list = status != null
                ? inventoryCheckRepository.findAllByStatusCodeOrderByCreatedAtDesc(status.trim().toUpperCase(java.util.Locale.ROOT))
                : inventoryCheckRepository.findAllByOrderByCreatedAtDesc();
        return list.stream().map(this::toShortDto).toList();
    }

    @Transactional(readOnly = true)
    public Slice<InventoryCheckItemDto> getCheckItems(UUID checkId, Pageable pageable) {
        if (!inventoryCheckRepository.existsById(checkId)) {
            throw new InventoryCheckNotFoundException(checkId);
        }
        return inventoryCheckRepository.findItemsByCheckId(checkId, pageable);
    }

    @CacheEvict(cacheManager = "warehouseCacheManager", value = "warehouseLockStatus", key = "'isLocked'")
    @Transactional
    public InventoryCheckDto start(UUID inventoryCheckId) {
        warehouseLockStatusService.lockForInventoryStart();
        InventoryCheck check = getOrThrow(inventoryCheckId);

        if (!check.getStatus().isInitial()) {
            throw new InvalidInventoryStatusException(check.getStatus().getCode(), "initial=true");
        }
        if (inventoryCheckRepository.existsByStatusLocksWarehouseTrue()) {
            throw new InventoryAlreadyInProgressException();
        }

        // Черновик мог быть создан заранее, пока склад продолжал работать.
        // На старте формируем новый атомарный снимок актуальных остатков.
        inventoryCheckItemRepository.deleteAllByCheckId(inventoryCheckId);
        inventoryCheckItemRepository.bulkInsertItemsForCheck(inventoryCheckId);

        check.setStatus(statusRuleRepository.findByLocksWarehouseTrueAndActiveTrue()
                .orElseThrow(() -> new IllegalStateException("Не настроен блокирующий статус инвентаризации")));
        check.setStartedAt(ZonedDateTime.now());
        check.setUpdatedAt(ZonedDateTime.now());
        return toShortDto(inventoryCheckRepository.save(check));
    }

    @Transactional
    public void recordActualQuantity(UUID inventoryCheckId, UUID itemId, BigDecimal actualQuantity) {
        InventoryCheck check = getOrThrow(inventoryCheckId);
        if (!check.getStatus().isAllowsCounting()) {
            throw new InvalidInventoryStatusException(check.getStatus().getCode(), "allowsCounting=true");
        }

        if (actualQuantity == null || actualQuantity.signum() < 0) {
            throw new IllegalArgumentException("Фактический остаток не может быть отрицательным");
        }
        int updatedRows = inventoryCheckItemRepository.updateActualQuantity(inventoryCheckId, itemId, actualQuantity);
        if (updatedRows == 0) {
            throw new IllegalArgumentException("Позиция не найдена в текущей инвентаризации: " + itemId);
        }
    }

    @CacheEvict(cacheManager = "warehouseCacheManager", value = "warehouseLockStatus", key = "'isLocked'")
    @Transactional
    public InventoryCheckDto complete(UUID inventoryCheckId) {
        InventoryCheck check = getOrThrow(inventoryCheckId);

        if (!check.getStatus().isAllowsCounting()) {
            throw new InvalidInventoryStatusException(check.getStatus().getCode(), "allowsCounting=true");
        }

        boolean hasUncountedItems = inventoryCheckItemRepository.existsUncountedItems(inventoryCheckId);
        if (hasUncountedItems) {
            throw new IllegalStateException("Невозможно завершить инвентаризацию: присутствуют непересчитанные позиции.");
        }

        stockService.applyInventoryAdjustments(check.getId());

        check.setStatus(statusRuleRepository.findByMarksCompletedTrueAndActiveTrue()
                .orElseThrow(() -> new IllegalStateException("Не настроен статус завершения инвентаризации")));
        check.setCompletedAt(ZonedDateTime.now());
        check.setUpdatedAt(ZonedDateTime.now());
        return toShortDto(inventoryCheckRepository.save(check));
    }

    @CacheEvict(cacheManager = "warehouseCacheManager", value = "warehouseLockStatus", key = "'isLocked'")
    @Transactional
    public InventoryCheckDto cancel(UUID inventoryCheckId) {
        InventoryCheck check = getOrThrow(inventoryCheckId);

        if (check.getStatus().isTerminal()) {
            throw new InvalidInventoryStatusException(check.getStatus().getCode(), "terminal=false");
        }

        check.setStatus(statusRuleRepository.findByMarksCancelledTrueAndActiveTrue()
                .orElseThrow(() -> new IllegalStateException("Не настроен статус отмены инвентаризации")));
        check.setCompletedAt(ZonedDateTime.now());
        check.setUpdatedAt(ZonedDateTime.now());
        return toShortDto(inventoryCheckRepository.save(check));
    }

    private InventoryCheck getOrThrow(UUID id) {
        return inventoryCheckRepository.findById(id)
                .orElseThrow(() -> new InventoryCheckNotFoundException(id));
    }

    /**
     * Маппит только базовую информацию об инвентаризации.
     * Позиции (items) возвращаются пустыми, так как они запрашиваются отдельно через getCheckItems с пагинацией.
     */
    private InventoryCheckDto toShortDto(InventoryCheck c) {
        return new InventoryCheckDto(
                c.getId(),
                c.getStatus().getCode(),
                c.getStartedAt(),
                c.getCompletedAt(),
                c.getCreatedByUserId(),
                c.getComment(),
                Collections.emptyList()
        );
    }
}

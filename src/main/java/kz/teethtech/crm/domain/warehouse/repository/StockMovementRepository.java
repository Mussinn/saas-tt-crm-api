package kz.teethtech.crm.domain.warehouse.repository;

import kz.teethtech.crm.domain.warehouse.entity.StockMovement;
import kz.teethtech.crm.domain.warehouse.entity.StockMovementTypeRule;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.ZonedDateTime;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface StockMovementRepository extends JpaRepository<StockMovement, UUID> {

    /**
     * Используется для идемпотентности: проверка перед записью движения,
     * не было ли уже точно такого же по этому referenceId.
     */
    boolean existsByNomenclatureIdAndReferenceTypeAndReferenceIdAndMovementType(
            UUID nomenclatureId, String referenceType, UUID referenceId, StockMovementTypeRule movementType);

    Slice<StockMovement> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @Query("""
        select m
        from StockMovement m
        join fetch m.nomenclature
        join fetch m.movementType
        where m.createdAt between :startDate and :endDate
          and (
            (m.referenceType in ('ORDER_COMPLETED', 'ORDER_STAGE_USAGE', 'TASK_MATERIAL_FINALIZED')
             and m.movementType.decreasesStock = true)
            or
            (m.referenceType = 'PURCHASE_RECEIPT' and m.movementType.increasesStock = true)
          )
        order by m.createdAt asc, m.referenceType asc
        """)
    List<StockMovement> findAccountingMovementsByPeriod(@Param("startDate") ZonedDateTime startDate,
                                                        @Param("endDate") ZonedDateTime endDate);

    @Query("""
        select coalesce(sum(m.totalCost), 0)
        from StockMovement m
        where m.referenceType in ('ORDER_COMPLETED', 'ORDER_STAGE_USAGE', 'TASK_MATERIAL_FINALIZED')
          and m.movementType.decreasesStock = true
          and m.createdAt between :startDate and :endDate
        """)
    BigDecimal sumOrderMaterialCostByPeriod(@Param("startDate") ZonedDateTime startDate,
                                            @Param("endDate") ZonedDateTime endDate);

    @Query("""
        select coalesce(sum(m.totalCost), 0)
        from StockMovement m
        where m.referenceType = 'PURCHASE_RECEIPT'
          and m.movementType.increasesStock = true
          and m.createdAt between :startDate and :endDate
        """)
    BigDecimal sumPurchaseReceiptCostByPeriod(@Param("startDate") ZonedDateTime startDate,
                                               @Param("endDate") ZonedDateTime endDate);

    @Query("""
        select coalesce(sum(m.quantity), 0)
        from StockMovement m
        where m.nomenclature.id = :nomenclatureId
          and m.referenceType = 'ORDER_STAGE_USAGE'
          and m.referenceId in :usageIds
          and m.movementType.decreasesStock = true
        """)
    BigDecimal sumHistoricalStageWriteOff(@Param("nomenclatureId") UUID nomenclatureId,
                                           @Param("usageIds") java.util.Collection<UUID> usageIds);

    @Query("""
        select coalesce(sum(m.totalCost), 0)
        from StockMovement m
        where m.nomenclature.id = :nomenclatureId
          and ((m.referenceType = 'TASK_MATERIAL_FINALIZED' and m.referenceId = :taskId)
            or (m.referenceType = 'ORDER_STAGE_USAGE' and m.referenceId in :usageIds))
          and m.movementType.decreasesStock = true
        """)
    BigDecimal sumFinalizedTaskMaterialCost(@Param("taskId") UUID taskId,
                                             @Param("nomenclatureId") UUID nomenclatureId,
                                             @Param("usageIds") java.util.Collection<UUID> usageIds);

    @Modifying
    @Query(value = """
        INSERT INTO t_stock_movement (
            id, 
            nomenclature_id, 
            movement_type, 
            quantity, 
            reason, 
            reference_type, 
            reference_id, 
            balance_after, 
            standard_quantity,
            waste_quantity,
            standard_cost,
            waste_cost,
            created_at, 
            updated_at
        )
        SELECT 
            gen_random_uuid(),
            item.nomenclature_id,
            (SELECT code FROM t_stock_movement_types WHERE is_inventory_adjustment = TRUE AND is_active = TRUE),
            ABS(item.actual_quantity - item.expected_quantity),
            CASE 
                WHEN item.actual_quantity > item.expected_quantity THEN 'Инвентаризация: обнаружены излишки'
                ELSE 'Инвентаризация: обнаружена недостача'
            END,
            'INVENTORY',
            item.inventory_check_id,
            item.actual_quantity,
            ABS(item.actual_quantity - item.expected_quantity),
            0,
            0,
            0,
            :now,
            :now
        FROM t_inventory_check_item item
        WHERE item.inventory_check_id = :checkId 
          AND item.actual_quantity IS NOT NULL
          AND item.actual_quantity <> item.expected_quantity
        """, nativeQuery = true)
    void bulkRecordInventoryMovements(@Param("checkId") UUID checkId, @Param("now") ZonedDateTime now);
}

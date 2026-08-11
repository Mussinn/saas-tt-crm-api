package kz.teethtech.crm.domain.warehouse.entity;

import jakarta.persistence.*;
import kz.teethtech.crm.shared.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Append-only журнал. Никогда не апдейтится, только INSERT.
 * Unique-индекс на (reference_type, reference_id, movement_type) в миграции
 * делает повторное списание по тому же referenceId no-op через try/catch
 * DataIntegrityViolationException — защита от двойного списания при ретраях.
 */
@Entity
@Table(name = "t_stock_movement")
@Getter @Setter
public class StockMovement extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nomenclature_id", nullable = false)
    private Nomenclature nomenclature;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "movement_type", referencedColumnName = "code", nullable = false)
    private StockMovementTypeRule movementType;

    @Column(name = "quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal quantity;

    @Column(name = "reason")
    private String reason;

    @Column(name = "reference_type", nullable = false)
    private String referenceType;

    @Column(name = "reference_id", nullable = false)
    private UUID referenceId;

    @Column(name = "balance_after", precision = 19, scale = 4)
    private BigDecimal balanceAfter;

    /**
     * Historical cost of this movement. It is captured at write-off time so
     * later purchase price changes do not rewrite already closed reports.
     */
    @Column(name = "total_cost", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalCost = BigDecimal.ZERO;

    @Column(name = "standard_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal standardQuantity = BigDecimal.ZERO;

    @Column(name = "waste_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal wasteQuantity = BigDecimal.ZERO;

    @Column(name = "standard_cost", nullable = false, precision = 19, scale = 4)
    private BigDecimal standardCost = BigDecimal.ZERO;

    @Column(name = "waste_cost", nullable = false, precision = 19, scale = 4)
    private BigDecimal wasteCost = BigDecimal.ZERO;
}

package kz.teethtech.crm.domain.warehouse.entity;

import jakarta.persistence.*;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.shared.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/** Immutable material plan snapshot created together with the task reserve. */
@Entity
@Table(name = "t_task_material_plan", uniqueConstraints =
        @UniqueConstraint(columnNames = {"order_task_id", "nomenclature_id"}))
@Getter
@Setter
public class TaskMaterialPlan extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_task_id", nullable = false)
    private OrderTask orderTask;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nomenclature_id", nullable = false)
    private Nomenclature nomenclature;

    @Column(name = "standard_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal standardQuantity;

    @Column(name = "waste_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal wasteQuantity;

    @Column(name = "planned_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal plannedQuantity;
}

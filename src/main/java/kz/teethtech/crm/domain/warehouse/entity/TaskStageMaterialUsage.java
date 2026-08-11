package kz.teethtech.crm.domain.warehouse.entity;

import jakarta.persistence.*;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.domain.workflow.entity.WorkflowStep;
import kz.teethtech.crm.shared.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "t_task_stage_material_usage", uniqueConstraints =
        @UniqueConstraint(columnNames = {"report_id", "nomenclature_id"}))
@Getter @Setter
public class TaskStageMaterialUsage extends BaseEntity {
    @Column(name = "report_id", nullable = false)
    private UUID reportId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_task_id", nullable = false)
    private OrderTask orderTask;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workflow_step_id", nullable = false)
    private WorkflowStep workflowStep;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "from_status_id", nullable = false)
    private OrderStatus fromStatus;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "to_status_id", nullable = false)
    private OrderStatus toStatus;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nomenclature_id", nullable = false)
    private Nomenclature nomenclature;
    @Column(name = "actor_id", nullable = false)
    private UUID actorId;
    @Column(name = "issued_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal issuedQuantity;
    @Column(name = "consumed_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal consumedQuantity;
    @Column(name = "waste_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal wasteQuantity;
    @Column(name = "returned_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal returnedQuantity;
    @Column(name = "note")
    private String note;
}

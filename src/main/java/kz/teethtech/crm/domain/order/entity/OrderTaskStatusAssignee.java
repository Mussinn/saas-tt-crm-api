package kz.teethtech.crm.domain.order.entity;

import jakarta.persistence.*;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.shared.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(
        name = "t_order_task_status_assignees",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_task_status_assignee",
                columnNames = {"order_task_id", "status_id"}
        )
)
@Getter
@Setter
public class OrderTaskStatusAssignee extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_task_id", nullable = false)
    private OrderTask orderTask;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "status_id", nullable = false)
    private OrderStatus status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
}

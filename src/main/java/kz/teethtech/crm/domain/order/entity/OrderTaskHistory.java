package kz.teethtech.crm.domain.order.entity;

import jakarta.persistence.*;
import kz.teethtech.crm.shared.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;

import java.time.OffsetDateTime; // Используйте OffsetDateTime, как в SQL
import java.util.UUID;

@Entity
@Table(name = "t_order_task_history")
@Getter
@Setter
public class OrderTaskHistory extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id", nullable = false)
    private OrderTask task;

    @Column(name = "field_name")
    private String fieldName;

    @Column(name = "old_value")
    private String oldValue;

    @Column(name = "new_value")
    private String newValue;

    @Column(name = "comment")
    private String comment;

    @CreatedBy
    @Column(name = "changed_by")
    private UUID changedBy;
}
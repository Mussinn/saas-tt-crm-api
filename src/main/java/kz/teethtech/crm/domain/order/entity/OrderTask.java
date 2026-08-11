package kz.teethtech.crm.domain.order.entity;

import jakarta.persistence.*;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.dictionary.entity.Color;
import kz.teethtech.crm.domain.dictionary.entity.Material;
import kz.teethtech.crm.domain.dictionary.entity.WorkType;
import kz.teethtech.crm.domain.finance.entity.SalaryStatement;
import kz.teethtech.crm.domain.order.enums.AssignmentMode;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.shared.entity.SoftDeleteBaseEntity;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "t_order_tasks")
@Getter
@Setter
public class OrderTask extends SoftDeleteBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "status_id")
    private OrderStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "work_type_id")
    private WorkType workType;

    private Integer quantity = 1;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "color_id")
    private Color color;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "t_order_task_materials",
            joinColumns = @JoinColumn(name = "order_task_id"),
            inverseJoinColumns = @JoinColumn(name = "material_id"))
    @OrderBy("name ASC")
    private Set<Material> materials = new LinkedHashSet<>();

    @Column(name = "price_per_unit", nullable = false)
    private BigDecimal pricePerUnit = BigDecimal.ZERO;

    @Column(name = "discount_percent", nullable = false)
    private BigDecimal discountPercent = BigDecimal.ZERO;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dental_technician_id")
    private User dentalTechnician;

    @Enumerated(EnumType.STRING)
    @Column(name = "assignment_mode", nullable = false, length = 20)
    private AssignmentMode assignmentMode = AssignmentMode.AUTO;

    @OneToMany(mappedBy = "orderTask", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderTaskStatusAssignee> statusAssignees = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "salary_statement_id")
    private SalaryStatement salaryStatement;

    @Column(name = "salary_earned_amount", precision = 12, scale = 2)
    private BigDecimal salaryEarnedAmount;

    @Column(name = "materials_finalized_at")
    private OffsetDateTime materialsFinalizedAt;

    @Column(name = "total_task", insertable = false, updatable = false)
    private BigDecimal totalTask;

    @ElementCollection
    @CollectionTable(
            name = "t_order_task_teeth",
            joinColumns = @JoinColumn(name = "order_task_id")
    )
    @Column(name = "tooth_number")
    private List<Integer> toothNumbers = new ArrayList<>();

    public void updateTeeth(List<Integer> newToothNumbers) {
        if (newToothNumbers == null) {
            return;
        }
        this.toothNumbers.clear();
        this.toothNumbers.addAll(newToothNumbers);
    }

    public void addStatusAssignee(OrderTaskStatusAssignee assignee) {
        statusAssignees.add(assignee);
        assignee.setOrderTask(this);
    }
}

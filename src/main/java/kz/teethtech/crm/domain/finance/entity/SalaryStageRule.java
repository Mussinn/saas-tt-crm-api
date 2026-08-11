package kz.teethtech.crm.domain.finance.entity;

import jakarta.persistence.*;
import kz.teethtech.crm.domain.dictionary.entity.WorkType;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.shared.entity.SoftDeleteBaseEntity;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "t_salary_stage_rules")
@Getter @Setter
public class SalaryStageRule extends SoftDeleteBaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private SalaryPlan plan;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "work_type_id")
    private WorkType workType;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "status_id")
    private OrderStatus status;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false)
    private String treatment;
    @Column(name = "calculation_type", nullable = false)
    private String calculationType;
    @Column(nullable = false, precision = 14, scale = 4)
    private BigDecimal rate = BigDecimal.ZERO;
    @Column(nullable = false)
    private int priority;
    @Column(nullable = false)
    private boolean active = true;
    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;
    @Column(name = "effective_to")
    private LocalDate effectiveTo;
}

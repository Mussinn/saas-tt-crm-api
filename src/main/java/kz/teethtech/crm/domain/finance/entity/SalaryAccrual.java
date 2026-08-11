package kz.teethtech.crm.domain.finance.entity;

import jakarta.persistence.*;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.shared.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.ZonedDateTime;

@Entity
@Table(name = "t_salary_accruals")
@Getter @Setter
public class SalaryAccrual extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "employee_id")
    private User employee;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_task_id")
    private OrderTask orderTask;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "status_id")
    private OrderStatus status;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "rule_id")
    private SalaryStageRule rule;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "salary_statement_id")
    private SalaryStatement salaryStatement;
    @Column(nullable = false) private String treatment;
    @Column(name = "calculation_type", nullable = false) private String calculationType;
    @Column(nullable = false, precision = 14, scale = 4) private BigDecimal quantity;
    @Column(nullable = false, precision = 14, scale = 4) private BigDecimal rate;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal amount;
    @Column(name = "earned_at", nullable = false) private ZonedDateTime earnedAt;
    private String comment;
}

package kz.teethtech.crm.domain.finance.entity;

import jakarta.persistence.*;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.shared.entity.SoftDeleteBaseEntity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;

@Entity
@Table(name = "t_salary_statements")
@Getter
@Setter
@NoArgsConstructor
public class SalaryStatement extends SoftDeleteBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private User employee;

    @Column(name = "start_date", nullable = false)
    private ZonedDateTime startDate;

    @Column(name = "end_date", nullable = false)
    private ZonedDateTime endDate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_type", referencedColumnName = "code", nullable = false)
    private SalaryPaymentTypeRule paymentType;

    @Column(name = "base_salary_amount", precision = 12, scale = 2)
    private BigDecimal baseSalaryAmount = BigDecimal.ZERO;

    @Column(name = "piecework_amount", precision = 12, scale = 2)
    private BigDecimal pieceworkAmount = BigDecimal.ZERO;

    @Column(name = "total_amount", precision = 12, scale = 2, nullable = false)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "total_tasks_count", nullable = false)
    private Integer totalTasksCount = 0;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "status", referencedColumnName = "code", nullable = false)
    private SalaryStatementStatusRule status;

    @Column(name = "paid_at")
    private ZonedDateTime paidAt;

    @Column(name = "comment")
    private String comment;

    @Column(name = "gross_accrued_amount", precision = 14, scale = 2, nullable = false)
    private BigDecimal grossAccruedAmount = BigDecimal.ZERO;

    @Column(name = "carry_in_amount", precision = 14, scale = 2, nullable = false)
    private BigDecimal carryInAmount = BigDecimal.ZERO;

    @Column(name = "carry_out_amount", precision = 14, scale = 2, nullable = false)
    private BigDecimal carryOutAmount = BigDecimal.ZERO;

    @Column(name = "monthly_cap_snapshot", precision = 14, scale = 2)
    private BigDecimal monthlyCapSnapshot;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id")
    private SalaryPlan plan;
}

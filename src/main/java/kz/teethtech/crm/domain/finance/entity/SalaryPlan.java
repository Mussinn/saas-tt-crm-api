package kz.teethtech.crm.domain.finance.entity;

import jakarta.persistence.*;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.shared.entity.SoftDeleteBaseEntity;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "t_salary_plans")
@Getter @Setter
public class SalaryPlan extends SoftDeleteBaseEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;
    @Column(nullable = false)
    private String name;
    @Column(name = "base_salary", nullable = false, precision = 14, scale = 2)
    private BigDecimal baseSalary = BigDecimal.ZERO;
    @Column(name = "monthly_cap", precision = 14, scale = 2)
    private BigDecimal monthlyCap;
    @Column(name = "cap_mode", nullable = false)
    private String capMode = "TOTAL";
    @Column(name = "carry_forward", nullable = false)
    private boolean carryForward = true;
    @Column(nullable = false)
    private boolean active = true;
    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;
    @Column(name = "effective_to")
    private LocalDate effectiveTo;
}

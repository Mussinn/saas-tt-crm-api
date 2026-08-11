package kz.teethtech.crm.domain.finance.entity;

import jakarta.persistence.*;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.shared.entity.SoftDeleteBaseEntity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "t_salary_configs")
@Getter
@Setter
@NoArgsConstructor
public class SalaryConfig extends SoftDeleteBaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_type", referencedColumnName = "code", nullable = false)
    private SalaryPaymentTypeRule paymentType;

    @Column(name = "base_salary", precision = 12, scale = 2)
    private BigDecimal baseSalary = BigDecimal.ZERO; // Фиксированный оклад

    @Column(name = "commission_percent", precision = 5, scale = 2)
    private BigDecimal commissionPercent = BigDecimal.ZERO; // % от закрытых работ
}

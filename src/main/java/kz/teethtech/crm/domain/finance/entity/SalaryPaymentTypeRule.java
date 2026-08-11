package kz.teethtech.crm.domain.finance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "t_salary_payment_types")
@Getter
@Setter
public class SalaryPaymentTypeRule {
    @Id
    private String code;
    private String name;
    private String description;
    @Column(name = "includes_base_salary", nullable = false)
    private boolean includesBaseSalary;
    @Column(name = "includes_piecework", nullable = false)
    private boolean includesPiecework;
    @Column(name = "is_active", nullable = false)
    private boolean active = true;
}

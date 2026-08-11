package kz.teethtech.crm.domain.finance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "t_salary_statement_statuses")
@Getter
@Setter
public class SalaryStatementStatusRule {
    @Id
    private String code;
    private String name;
    private String description;
    @Column(name = "is_initial", nullable = false)
    private boolean initial;
    @Column(name = "marks_paid", nullable = false)
    private boolean marksPaid;
    @Column(name = "is_terminal", nullable = false)
    private boolean terminal;
    @Column(name = "is_deletable", nullable = false)
    private boolean deletable;
    @Column(name = "is_active", nullable = false)
    private boolean active = true;
}

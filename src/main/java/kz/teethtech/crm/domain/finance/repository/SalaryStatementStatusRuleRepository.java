package kz.teethtech.crm.domain.finance.repository;

import kz.teethtech.crm.domain.finance.entity.SalaryStatementStatusRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SalaryStatementStatusRuleRepository extends JpaRepository<SalaryStatementStatusRule, String> {
    Optional<SalaryStatementStatusRule> findByInitialTrueAndActiveTrue();
    Optional<SalaryStatementStatusRule> findByMarksPaidTrueAndActiveTrue();
    Optional<SalaryStatementStatusRule> findByInitialTrue();
    Optional<SalaryStatementStatusRule> findByMarksPaidTrue();
    List<SalaryStatementStatusRule> findAllByOrderByCodeAsc();
}

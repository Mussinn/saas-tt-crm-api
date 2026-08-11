package kz.teethtech.crm.domain.finance.repository;

import kz.teethtech.crm.domain.finance.entity.SalaryPaymentTypeRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SalaryPaymentTypeRuleRepository extends JpaRepository<SalaryPaymentTypeRule, String> {
    List<SalaryPaymentTypeRule> findAllByOrderByCodeAsc();
}

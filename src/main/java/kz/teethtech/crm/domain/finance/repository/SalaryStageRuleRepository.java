package kz.teethtech.crm.domain.finance.repository;

import kz.teethtech.crm.domain.finance.entity.SalaryStageRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SalaryStageRuleRepository extends JpaRepository<SalaryStageRule, UUID> {
    List<SalaryStageRule> findAllByPlanIdAndDeletedAtIsNullOrderByPriorityDesc(UUID planId);
}

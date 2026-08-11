package kz.teethtech.crm.domain.workflow.repository;import kz.teethtech.crm.domain.workflow.entity.SlaRule;import org.springframework.data.jpa.repository.JpaRepository;import java.util.*;
public interface SlaRuleRepository extends JpaRepository<SlaRule,UUID>{List<SlaRule>findAllByActiveTrue();}

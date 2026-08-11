package kz.teethtech.crm.domain.finance.repository;

import kz.teethtech.crm.domain.finance.entity.InvoiceStatusRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InvoiceStatusRuleRepository extends JpaRepository<InvoiceStatusRule, String> {
    Optional<InvoiceStatusRule> findByInitialTrueAndActiveTrue();
    Optional<InvoiceStatusRule> findByIssuedTrueAndActiveTrue();
    Optional<InvoiceStatusRule> findByPartialTrueAndActiveTrue();
    Optional<InvoiceStatusRule> findByPaidTrueAndActiveTrue();
    List<InvoiceStatusRule> findAllByCancelledTrue();
}

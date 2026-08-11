package kz.teethtech.crm.domain.finance.repository;

import kz.teethtech.crm.domain.finance.entity.InvoicePayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

public interface InvoicePaymentRepository extends JpaRepository<InvoicePayment, UUID> {

    List<InvoicePayment> findByInvoice_IdOrderByPaidAtDesc(UUID invoiceId);

    @Query("""
            select p
            from InvoicePayment p
            join fetch p.invoice i
            join fetch i.clinic
            left join fetch i.order
            where p.paidAt >= :startDate
              and p.paidAt <= :endDate
              and p.reversedAt is null
            order by p.paidAt asc, i.invoiceNumber asc
            """)
    List<InvoicePayment> findActivePaymentsByPeriodWithAccountingRelations(
            @Param("startDate") ZonedDateTime startDate,
            @Param("endDate") ZonedDateTime endDate
    );

    @Query("""
            select coalesce(sum(p.amount), 0)
            from InvoicePayment p
            where p.paidAt >= :startDate
              and p.paidAt <= :endDate
              and p.reversedAt is null
            """)
    BigDecimal sumActivePaymentsByPeriod(
            @Param("startDate") ZonedDateTime startDate,
            @Param("endDate") ZonedDateTime endDate
    );
}

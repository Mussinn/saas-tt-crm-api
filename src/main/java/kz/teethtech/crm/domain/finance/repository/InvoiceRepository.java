package kz.teethtech.crm.domain.finance.repository;

import jakarta.persistence.LockModeType;
import kz.teethtech.crm.domain.finance.entity.Invoice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Invoice i where i.id = :id")
    Optional<Invoice> findForUpdate(@Param("id") UUID id);

    @Query("""
            select i from Invoice i
            where (:orderId is null or i.order.id = :orderId)
              and (:clinicId is null or i.clinic.id = :clinicId)
            order by i.createdAt desc
            """)
    Page<Invoice> findAllFiltered(
            @Param("orderId") UUID orderId,
            @Param("clinicId") UUID clinicId,
            Pageable pageable
    );

    List<Invoice> findByOrder_IdOrderByCreatedAtDesc(UUID orderId);
}

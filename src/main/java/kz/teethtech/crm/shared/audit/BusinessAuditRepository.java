package kz.teethtech.crm.shared.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface BusinessAuditRepository extends JpaRepository<BusinessAuditEvent, UUID> {
    Page<BusinessAuditEvent> findAllByOrderByOccurredAtDesc(Pageable pageable);
}

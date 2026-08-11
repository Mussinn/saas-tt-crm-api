package kz.teethtech.crm.domain.integration.repository;

import kz.teethtech.crm.domain.integration.entity.IncomingRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface IncomingRequestStatusRepository extends JpaRepository<IncomingRequestStatus, String> {
    Optional<IncomingRequestStatus> findByInitialTrueAndActiveTrue();
    Optional<IncomingRequestStatus> findByInReviewTrueAndActiveTrue();
    Optional<IncomingRequestStatus> findByAcceptedTrueAndActiveTrue();
    Optional<IncomingRequestStatus> findByRejectedTrueAndActiveTrue();
    List<IncomingRequestStatus> findAllByOrderByNameAsc();
}

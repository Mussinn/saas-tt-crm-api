package kz.teethtech.crm.domain.integration.repository;

import kz.teethtech.crm.domain.integration.entity.IncomingRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;

public interface IncomingRequestRepository extends JpaRepository<IncomingRequest, UUID> {
    @EntityGraph(attributePaths = {"source", "status", "processedBy", "createdOrder"})
    Optional<IncomingRequest> findBySourceCodeAndExternalId(String sourceCode, String externalId);

    @EntityGraph(attributePaths = {"source", "status", "processedBy", "createdOrder"})
    Optional<IncomingRequest> findDetailedById(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"source", "status", "processedBy", "createdOrder"})
    Optional<IncomingRequest> findForUpdateById(UUID id);

    @EntityGraph(attributePaths = {"source", "status", "processedBy", "createdOrder"})
    Slice<IncomingRequest> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"source", "status", "processedBy", "createdOrder"})
    Slice<IncomingRequest> findAllByStatusCodeOrderByCreatedAtDesc(String statusCode, Pageable pageable);
}

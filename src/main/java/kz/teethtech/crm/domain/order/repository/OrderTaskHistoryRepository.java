package kz.teethtech.crm.domain.order.repository;

import kz.teethtech.crm.domain.order.entity.OrderTaskHistory;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrderTaskHistoryRepository extends JpaRepository<OrderTaskHistory, UUID> {
    Slice<OrderTaskHistory> findAllByTaskIdOrderByCreatedAtDesc(
            UUID taskId,
            Pageable pageable
    );
}

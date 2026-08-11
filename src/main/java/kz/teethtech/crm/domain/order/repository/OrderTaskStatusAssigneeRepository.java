package kz.teethtech.crm.domain.order.repository;

import kz.teethtech.crm.domain.order.entity.OrderTaskStatusAssignee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderTaskStatusAssigneeRepository extends JpaRepository<OrderTaskStatusAssignee, UUID> {

    @Query("""
            SELECT a FROM OrderTaskStatusAssignee a
            JOIN FETCH a.user
            JOIN FETCH a.status
            WHERE a.orderTask.id = :taskId
            """)
    List<OrderTaskStatusAssignee> findAllByOrderTaskId(@Param("taskId") UUID taskId);

    @Query("""
            SELECT a FROM OrderTaskStatusAssignee a
            JOIN FETCH a.user
            WHERE a.orderTask.id = :taskId AND a.status.id = :statusId
            """)
    Optional<OrderTaskStatusAssignee> findByOrderTaskIdAndStatusId(
            @Param("taskId") UUID taskId,
            @Param("statusId") UUID statusId
    );

    void deleteAllByOrderTaskId(UUID orderTaskId);
}

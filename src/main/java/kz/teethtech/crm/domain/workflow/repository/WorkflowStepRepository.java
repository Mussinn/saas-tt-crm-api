package kz.teethtech.crm.domain.workflow.repository;

import io.lettuce.core.dynamic.annotation.Param;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.domain.workflow.entity.WorkflowStep;
import kz.teethtech.crm.domain.dictionary.entity.WorkType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface WorkflowStepRepository extends JpaRepository<WorkflowStep, UUID> {

    @Query("""
            SELECT ws.fromStatus FROM WorkflowStep ws
            WHERE ws.workType.id = :workTypeId
              AND ws.fromStatus.initial = true
              AND ws.deletedAt IS NULL
            ORDER BY ws.sortOrder
            """)
    List<OrderStatus> findInitialStatuses(@Param("workTypeId") UUID workTypeId);

    @Query("""
            SELECT ws FROM WorkflowStep ws
            JOIN FETCH ws.workType wt
            JOIN FETCH ws.fromStatus
            JOIN FETCH ws.toStatus
            WHERE ws.deletedAt IS NULL
              AND wt.deletedAt IS NULL
              AND wt.isActive = true
            ORDER BY wt.code, ws.sortOrder
            """)
    List<WorkflowStep> findAllActiveWithRelations();

    @EntityGraph(attributePaths = "toStatus")
    List<WorkflowStep> findAllByOrderBySortOrderAsc();

    List<WorkflowStep> findByWorkType_NameAndFromStatus_Id(String workTypeName, UUID fromStatusId);

    Optional<WorkflowStep> findByWorkType_CodeAndFromStatus_IdAndToStatus_Id(String workTypeCode, UUID fromStatusId, UUID toStatusId);

    @Query("SELECT ws FROM WorkflowStep ws " +
            "JOIN FETCH ws.toStatus " +
            "WHERE ws.workType.code = :workTypeCode " +
            "AND ws.fromStatus.id = :fromStatusId " +
            "AND ws.deletedAt IS NULL")
    List<WorkflowStep> findAvailableTransitions(
            @Param("workTypeCode") String workTypeCode,
            @Param("fromStatusId") UUID fromStatusId
    );

    @Query("SELECT DISTINCT s FROM WorkflowStep ws " +
            "JOIN ws.fromStatus s " +
            "JOIN ws.toStatus s2 " +
            "WHERE ws.workType.code IN :workTypeCodes " +
            "AND ws.deletedAt IS NULL " +
            "AND (s.id = ws.fromStatus.id OR s.id = ws.toStatus.id) " +
            "ORDER BY s.sortOrder ASC")
    List<OrderStatus> findDistinctStatusesByWorkTypeCodes(@Param("workTypeCodes") Set<String> workTypeCodes);

    @Query("SELECT ws FROM WorkflowStep ws " +
            "JOIN FETCH ws.workType " +
            "JOIN FETCH ws.fromStatus " +
            "JOIN FETCH ws.toStatus " +
            "WHERE ws.workType.id = :workTypeId AND ws.deletedAt IS NULL " +
            "ORDER BY ws.sortOrder ASC")
    List<WorkflowStep> findAllByWorkTypeIdWithRelations(@Param("workTypeId") UUID workTypeId);

    @Query("""
            SELECT ws FROM WorkflowStep ws
            WHERE ws.workType.code = :workTypeCode
              AND ws.toStatus.id = :toStatusId
              AND ws.deletedAt IS NULL
            ORDER BY ws.sortOrder ASC
            """)
    List<WorkflowStep> findIncomingSteps(
            @Param("workTypeCode") String workTypeCode,
            @Param("toStatusId") UUID toStatusId
    );

    boolean existsByWorkTypeAndFromStatusAndToStatusAndDeletedAtIsNull(WorkType workType, OrderStatus fromStatus, OrderStatus toStatus);

    long countByRequiredRole(String requiredRole);

    boolean existsByRequiredRoleAndDeletedAtIsNull(String requiredRole);
}

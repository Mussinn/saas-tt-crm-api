package kz.teethtech.crm.domain.warehouse.repository;

import kz.teethtech.crm.domain.warehouse.entity.TaskStageMaterialUsage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface TaskStageMaterialUsageRepository extends JpaRepository<TaskStageMaterialUsage, UUID> {
    boolean existsByOrderTask_Id(UUID taskId);
    boolean existsByReportId(UUID reportId);
    java.util.Optional<TaskStageMaterialUsage> findFirstByReportId(UUID reportId);
    List<TaskStageMaterialUsage> findByOrderTask_IdOrderByCreatedAtAsc(UUID taskId);
    List<TaskStageMaterialUsage> findByOrderTask_IdAndNomenclature_Id(UUID taskId, UUID nomenclatureId);

    @Query("""
        select u from TaskStageMaterialUsage u
        join fetch u.orderTask t
        join fetch t.order
        where u.id in :ids
        """)
    List<TaskStageMaterialUsage> findByIdInWithTask(@Param("ids") Collection<UUID> ids);
}

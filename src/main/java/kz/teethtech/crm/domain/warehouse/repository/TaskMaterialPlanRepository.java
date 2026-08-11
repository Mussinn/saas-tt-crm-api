package kz.teethtech.crm.domain.warehouse.repository;

import kz.teethtech.crm.domain.warehouse.entity.TaskMaterialPlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TaskMaterialPlanRepository extends JpaRepository<TaskMaterialPlan, UUID> {
    List<TaskMaterialPlan> findByOrderTask_IdOrderByNomenclature_NameAsc(UUID taskId);
    void deleteByOrderTask_Id(UUID taskId);
}

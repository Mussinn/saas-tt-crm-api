package kz.teethtech.crm.domain.workflow.entity; // Убедитесь в корректности пакета

import jakarta.persistence.*;
import kz.teethtech.crm.domain.dictionary.entity.WorkType;
import kz.teethtech.crm.shared.entity.SoftDeleteBaseEntity;
import lombok.*;

@Entity
@Table(name = "t_workflow_steps")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkflowStep extends SoftDeleteBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "work_type_id", nullable = false)
    private WorkType workType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "from_status_id", nullable = false)
    private OrderStatus fromStatus;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "to_status_id", nullable = false)
    private OrderStatus toStatus;

    @Column(name = "required_role", nullable = false)
    private String requiredRole;

    @Column(name = "sort_order")
    private Integer sortOrder;

    @Column(name = "material_report_required", nullable = false)
    private boolean materialReportRequired;

    @Column(name = "allow_unplanned_materials", nullable = false)
    private boolean allowUnplannedMaterials;
}

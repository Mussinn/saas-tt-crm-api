package kz.teethtech.crm.domain.workflow.dto;

import java.util.UUID;

public record WorkflowStepResponse(
        UUID id,
        UUID workTypeId,
        String workTypeName,
        UUID fromStatusId,
        String fromStatusCode,
        String fromStatusName,
        UUID toStatusId,
        String toStatusCode,
        String toStatusName,
        String requiredRole,
        Integer sortOrder,
        boolean materialReportRequired,
        boolean allowUnplannedMaterials
) {}

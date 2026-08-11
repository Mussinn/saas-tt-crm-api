package kz.teethtech.crm.domain.workflow.dto;

import java.util.List;
import java.util.UUID;

public record WorkTypeWorkflowResponse(
        UUID workTypeId,
        String workTypeCode,
        String workTypeName,
        List<WorkflowStepResponse> steps
) {}

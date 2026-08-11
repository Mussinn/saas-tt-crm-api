package kz.teethtech.crm.domain.workflow.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record WorkTypeWorkflowCreateRequest(
        @NotBlank String workTypeCode,
        @NotBlank String workTypeName,
        String description,
        @NotNull
        @Size(min = 1, message = "Workflow должен содержать минимум один промежуточный этап")
        List<@Valid WorkflowTemplateStageRequest> stages
) {}

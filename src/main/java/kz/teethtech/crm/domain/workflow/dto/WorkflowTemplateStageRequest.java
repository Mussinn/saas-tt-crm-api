package kz.teethtech.crm.domain.workflow.dto;

import jakarta.validation.constraints.NotBlank;

public record WorkflowTemplateStageRequest(
        @NotBlank String code,
        @NotBlank String name,
        String description,
        String colorHex,
        @NotBlank String requiredRole,
        Boolean materialReportRequired,
        Boolean allowUnplannedMaterials
) {}

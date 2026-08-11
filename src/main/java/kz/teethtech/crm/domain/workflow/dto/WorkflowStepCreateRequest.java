package kz.teethtech.crm.domain.workflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record WorkflowStepCreateRequest(
        @NotNull(message = "Тип работы обязателен") UUID workTypeId,
        @NotNull(message = "Начальный статус обязателен") UUID fromStatusId,
        @NotNull(message = "Целевой статус обязателен") UUID toStatusId,
        @NotBlank(message = "Необходимо указать роль исполнителя на этом этапе") String requiredRole,
        Integer sortOrder,
        Boolean materialReportRequired,
        Boolean allowUnplannedMaterials
) {}

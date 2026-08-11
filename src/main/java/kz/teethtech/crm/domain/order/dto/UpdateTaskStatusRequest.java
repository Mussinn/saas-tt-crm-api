package kz.teethtech.crm.domain.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

import java.util.UUID;
import java.util.List;
import kz.teethtech.crm.domain.warehouse.dto.StageMaterialUsageRequest;

@Builder
public record UpdateTaskStatusRequest(
        @NotNull(message = "Новый статус обязателен")
        UUID nextStatusId,

        String comment,
        UUID assignedUserId,
        UUID materialReportId,
        List<@Valid StageMaterialUsageRequest> materialUsages
) {
    public UpdateTaskStatusRequest(UUID nextStatusId, String comment, UUID assignedUserId) {
        this(nextStatusId, comment, assignedUserId, null, null);
    }
}

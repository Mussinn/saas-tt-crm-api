package kz.teethtech.crm.domain.order.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record StatusAssigneeRequestDto(
        @NotNull(message = "Укажите статус для назначения ответственного")
        UUID statusId,

        @NotNull(message = "Укажите ответственного сотрудника")
        UUID userId
) {}

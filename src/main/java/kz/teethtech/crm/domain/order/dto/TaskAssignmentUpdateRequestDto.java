package kz.teethtech.crm.domain.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import kz.teethtech.crm.domain.order.enums.AssignmentMode;

import java.util.List;

/**
 * Обновление режима назначения и/или плана ответственных по статусам.
 */
public record TaskAssignmentUpdateRequestDto(
        @NotNull(message = "Укажите режим назначения: AUTO или PREASSIGNED")
        AssignmentMode assignmentMode,

        @Valid
        List<StatusAssigneeRequestDto> statusAssignees
) {}

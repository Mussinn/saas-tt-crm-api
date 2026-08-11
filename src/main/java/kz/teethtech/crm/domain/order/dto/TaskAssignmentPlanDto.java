package kz.teethtech.crm.domain.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import kz.teethtech.crm.domain.order.enums.AssignmentMode;

import java.util.List;

public record TaskAssignmentPlanDto(
        @NotNull AssignmentMode assignmentMode,
        List<StatusAssigneeDto> statusAssignees
) {}

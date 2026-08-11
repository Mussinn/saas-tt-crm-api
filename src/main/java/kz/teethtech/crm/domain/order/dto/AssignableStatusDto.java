package kz.teethtech.crm.domain.order.dto;

import java.util.List;
import java.util.UUID;

public record AssignableStatusDto(
        UUID statusId,
        String statusCode,
        String statusName,
        String requiredRole,
        Integer sortOrder,
        List<UserAssignmentDto> eligibleAssignees
) {}

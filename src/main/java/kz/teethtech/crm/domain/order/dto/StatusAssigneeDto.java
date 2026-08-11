package kz.teethtech.crm.domain.order.dto;

import java.util.UUID;

public record StatusAssigneeDto(
        UUID statusId,
        String statusCode,
        String statusName,
        UUID userId,
        String userFullName
) {}

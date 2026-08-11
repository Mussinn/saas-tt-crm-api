package kz.teethtech.crm.domain.order.dto;

import java.util.List;
import java.util.UUID;

/** Доступный этап возврата на переделку и сотрудники, которые могут его выполнить. */
public record ReworkOptionDto(
        UUID statusId,
        String statusCode,
        String statusName,
        Integer sortOrder,
        String requiredRole,
        List<UserAssignmentDto> eligibleAssignees
) {}

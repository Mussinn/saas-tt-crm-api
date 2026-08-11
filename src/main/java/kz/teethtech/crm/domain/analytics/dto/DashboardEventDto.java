package kz.teethtech.crm.domain.analytics.dto;

import java.util.UUID;

public record DashboardEventDto(
        String eventType,   // например: "TASK_UPDATED", "ORDER_CREATED"
        UUID entityId,     // ID задачи или заказа
        String statusCode
) {
}

package kz.teethtech.crm.domain.order.dto;

import kz.teethtech.crm.domain.order.entity.OrderTask;
import java.util.UUID;

public record OrderTaskStatusChangedEvent(
        OrderTask task,
        String oldStatusCode,
        String newStatusCode,
        UUID changedByUserId,
        String comment
) {}
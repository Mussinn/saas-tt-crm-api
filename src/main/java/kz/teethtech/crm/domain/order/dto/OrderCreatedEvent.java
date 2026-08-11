package kz.teethtech.crm.domain.order.dto;

import kz.teethtech.crm.domain.order.entity.Order;
import java.util.UUID;

public record OrderCreatedEvent(
        Order order,
        UUID createdByUserId
) {}
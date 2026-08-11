package kz.teethtech.crm.domain.order.dto;

import java.util.UUID;

public record OrderCancelledEvent(UUID orderId) {
}

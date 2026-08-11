package kz.teethtech.crm.domain.order.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record OrderListResponseDto(
        UUID id,
        String orderNumber,
        String patientFullName,
        String summaryWorkType,
        boolean isActive,
        Integer quantity,
        BigDecimal pricePerUnit,
        BigDecimal discount,
        BigDecimal totalPrice,
        List<UUID> taskIds,
        String clinic
) {}
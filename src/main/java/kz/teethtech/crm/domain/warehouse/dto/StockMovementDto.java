package kz.teethtech.crm.domain.warehouse.dto;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.UUID;

public record StockMovementDto(
        UUID id,
        String nomenclatureName,
        String movementTypeCode,
        BigDecimal quantity,
        String reason,
        ZonedDateTime createdAt
) {}

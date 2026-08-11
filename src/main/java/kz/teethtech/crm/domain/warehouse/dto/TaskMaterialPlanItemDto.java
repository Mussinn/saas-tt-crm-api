package kz.teethtech.crm.domain.warehouse.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record TaskMaterialPlanItemDto(
        UUID nomenclatureId,
        String nomenclatureName,
        String unit,
        BigDecimal remainingStandardQuantity,
        BigDecimal remainingWasteQuantity,
        BigDecimal remainingReservedQuantity
) {}

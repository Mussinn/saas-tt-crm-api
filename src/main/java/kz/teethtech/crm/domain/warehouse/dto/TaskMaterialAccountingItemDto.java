package kz.teethtech.crm.domain.warehouse.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record TaskMaterialAccountingItemDto(
        UUID nomenclatureId,
        String nomenclatureName,
        String unit,
        BigDecimal plannedStandardQuantity,
        BigDecimal plannedWasteQuantity,
        BigDecimal plannedTotalQuantity,
        BigDecimal issuedQuantity,
        BigDecimal actualConsumedQuantity,
        BigDecimal actualWasteQuantity,
        BigDecimal returnedQuantity,
        BigDecimal actualWriteOffQuantity,
        BigDecimal varianceQuantity,
        BigDecimal finalizedCost
) {}

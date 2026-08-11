package kz.teethtech.crm.domain.warehouse.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record StockItemDto(
        UUID nomenclatureId,
        String name,
        String unit,
        BigDecimal currentQuantity,
        BigDecimal minStockLevel,
        String statusCode
) {

    public StockItemDto(UUID nomenclatureId, String name, String unit, BigDecimal currentQuantity, BigDecimal minStockLevel) {
        this(nomenclatureId, name, unit, currentQuantity, minStockLevel, null);
    }
}

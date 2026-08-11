package kz.teethtech.crm.domain.warehouse.dto;

import java.util.List;

public record StockOverviewDto(
        long totalPositionsCount,
        long lowStockCount,
        List<StockItemDto> items
) {}
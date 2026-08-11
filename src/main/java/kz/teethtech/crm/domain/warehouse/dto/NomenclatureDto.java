package kz.teethtech.crm.domain.warehouse.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Номенклатурная позиция склада (read-only снаружи)")
public record NomenclatureDto(

        @Schema(description = "ID номенклатуры")
        UUID id,

        @Schema(description = "Артикул", example = "ZR-A2-98")
        String code,

        @Schema(description = "Название позиции", example = "Zirconia HT A2")
        String name,

        @Schema(description = "Единица измерения", example = "шт")
        String unit,

        @Schema(description = "Минимальный остаток, ниже которого позиция считается дефицитной")
        BigDecimal minStockLevel,

        @Schema(description = "Активна ли позиция")
        boolean active,

        @Schema(description = "Текущий остаток на складе")
        BigDecimal currentStock
) {}
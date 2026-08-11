package kz.teethtech.crm.domain.warehouse.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Строка инвентаризации: ожидаемое vs фактическое количество по одной позиции")
public record InventoryCheckItemDto(

        @Schema(description = "ID строки инвентаризации")
        UUID id,

        @Schema(description = "ID номенклатуры")
        UUID nomenclatureId,

        @Schema(description = "Название номенклатурной позиции", example = "E-max Press LT")
        String nomenclatureName,

        @Schema(description = "Единица измерения", example = "уп")
        String unit,

        @Schema(description = "Ожидаемое количество (остаток на момент создания инвентаризации)")
        BigDecimal expectedQuantity,

        @Schema(description = "Фактическое количество. null — позиция ещё не пересчитана")
        BigDecimal actualQuantity,

        @Schema(description = "Расхождение (actual - expected). null, пока actualQuantity не задано")
        BigDecimal discrepancy
) {}
package kz.teethtech.crm.domain.warehouse.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

@Schema(description = "Запрос на фиксацию фактического количества по одной позиции инвентаризации")
public record RecordActualQuantityRequestDto(

        @Schema(description = "Фактически пересчитанное количество", example = "17", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        @DecimalMin(value = "0.0", message = "Количество не может быть отрицательным")
        BigDecimal actualQuantity
) {}
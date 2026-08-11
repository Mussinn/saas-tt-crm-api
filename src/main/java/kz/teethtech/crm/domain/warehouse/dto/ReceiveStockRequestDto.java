package kz.teethtech.crm.domain.warehouse.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

@Schema(description = "Запрос на ручной приход материала на склад (закупка/поставка)")
public record ReceiveStockRequestDto(

        @Schema(description = "Приходуемое количество", example = "12", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        @DecimalMin(value = "0.0001", message = "Количество должно быть положительным")
        BigDecimal quantity,

        @Schema(description = "Причина прихода, например номер накладной", example = "Накладная №348 от Ivoclar Kazakhstan",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Укажите причину прихода (например, номер накладной)")
        String reason
) {}
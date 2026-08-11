package kz.teethtech.crm.domain.warehouse.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;
@Schema(description="Диапазон уровня остатка. Границы задаются как currentQuantity / minStockLevel")
public record StockLevelRuleDto(
 @Schema(example="LOW") @NotBlank String code,
 @Schema(example="На грани") @NotBlank String name,
 @Schema(example="0.75",description="Включительная нижняя граница") @NotNull BigDecimal minRatio,
 @Schema(example="1.0",description="Исключительная верхняя граница; null означает бесконечность") BigDecimal maxRatio,
 boolean countsAsLow,
 @Schema(example="#F59E0B") String colorHex,
 @Schema(example="2") @NotNull Integer sortOrder,
 boolean active) {}

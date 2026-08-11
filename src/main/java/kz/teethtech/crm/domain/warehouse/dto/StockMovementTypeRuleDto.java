package kz.teethtech.crm.domain.warehouse.dto;
import jakarta.validation.constraints.NotBlank;
import io.swagger.v3.oas.annotations.media.Schema;
@Schema(description="Поведение типа складского движения; ровно один функциональный флаг должен быть true")
public record StockMovementTypeRuleDto(
 @Schema(example="OUT") @NotBlank String code,
 @Schema(example="Расход") @NotBlank String name,
 boolean increasesStock, boolean decreasesStock, boolean inventoryAdjustment, boolean active) {}

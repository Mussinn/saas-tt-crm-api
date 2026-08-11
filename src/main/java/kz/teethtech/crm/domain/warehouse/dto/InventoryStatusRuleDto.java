package kz.teethtech.crm.domain.warehouse.dto;
import jakarta.validation.constraints.NotBlank;
import io.swagger.v3.oas.annotations.media.Schema;
@Schema(description="Динамическое правило статуса инвентаризации")
public record InventoryStatusRuleDto(
 @Schema(example="IN_PROGRESS",description="Уникальный стабильный код") @NotBlank String code,
 @Schema(example="В процессе") @NotBlank String name,
 @Schema(description="Статус новой инвентаризации") boolean initial,
 @Schema(description="Блокирует обычные складские операции") boolean locksWarehouse,
 @Schema(description="Разрешает ввод фактического количества") boolean allowsCounting,
 @Schema(description="Используется командой завершения") boolean marksCompleted,
 @Schema(description="Используется командой отмены") boolean marksCancelled,
 @Schema(description="Из статуса нельзя продолжить процесс") boolean terminal,
 boolean active) {}

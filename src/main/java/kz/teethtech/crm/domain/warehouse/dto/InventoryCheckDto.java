package kz.teethtech.crm.domain.warehouse.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

@Schema(description = "Инвентаризация целиком со всеми строками")
public record InventoryCheckDto(

        @Schema(description = "ID инвентаризации")
        UUID id,

        @Schema(description = "Текущий статус")
        String statusCode,

        @Schema(description = "Дата и время начала (заполняется при переходе в IN_PROGRESS)")
        ZonedDateTime startedAt,

        @Schema(description = "Дата и время завершения/отмены")
        ZonedDateTime completedAt,

        @Schema(description = "ID пользователя, создавшего инвентаризацию")
        UUID createdByUserId,

        @Schema(description = "Комментарий к инвентаризации")
        String comment,

        @Schema(description = "Строки инвентаризации по каждой активной номенклатурной позиции на момент создания")
        List<InventoryCheckItemDto> items
) {}

package kz.teethtech.crm.domain.warehouse.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Запрос на создание черновика инвентаризации")
public record CreateInventoryCheckRequestDto(

        @Schema(description = "Произвольный комментарий к инвентаризации", example = "Плановая инвентаризация за июнь")
        String comment
) {}
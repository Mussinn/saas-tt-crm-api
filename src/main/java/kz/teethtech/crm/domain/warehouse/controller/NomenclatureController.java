package kz.teethtech.crm.domain.warehouse.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import kz.teethtech.crm.domain.warehouse.dto.NomenclatureDto;
import kz.teethtech.crm.domain.warehouse.service.NomenclatureService;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("nomenclature")
@RequiredArgsConstructor
@Tag(
        name = "8. Склад и Инвентаризация",
        description = "Справочник складских позиций, единиц измерения, минимальных уровней и признака активности."
)
@SecurityRequirement(name = "Bearer Authentication")
public class NomenclatureController {

    private final NomenclatureService nomenclatureService;

    @GetMapping
    @Operation(
            summary = "Получить список номенклатурных позиций склада",
            description = "🟡 **Доступ: Любой авторизованный пользователь** \n\n" +
                    "Возвращает пагинированный список (Slice) материалов и расходников с актуальными текущими остатками на складе. " +
                    "Используется техниками для проверки наличия материалов и кладовщиками для контроля остатков."
    )
    public ResponseEntity<Slice<NomenclatureDto>> getAll(
            @Parameter(description = "Флаг фильтрации: true — вернуть только активные для списания позиции")
            @RequestParam(required = false) Boolean activeOnly,

            @ParameterObject
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {

        return ResponseEntity.ok(nomenclatureService.getAll(activeOnly, pageable));
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Получить номенклатурную позицию по ID",
            description = "🟡 **Доступ: Любой авторизованный пользователь** \n\n" +
                    "Возвращает детальную карточку складской позиции с её характеристиками и текущим количеством."
    )
    @ApiResponse(responseCode = "404", description = "Номенклатурная позиция не найдена")
    public ResponseEntity<NomenclatureDto> getById(
            @Parameter(description = "Уникальный UUID номенклатуры") @PathVariable UUID id) {
        return ResponseEntity.ok(nomenclatureService.getById(id));
    }
}

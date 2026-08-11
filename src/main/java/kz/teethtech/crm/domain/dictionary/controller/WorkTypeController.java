package kz.teethtech.crm.domain.dictionary.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.dictionary.dto.WorkTypeDto;
import kz.teethtech.crm.domain.dictionary.service.WorkTypeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("work-types")
@RequiredArgsConstructor
@Tag(name = "5. Справочники Заказов", description = "Управление материалами, цветами, типами работ и статусами")
@SecurityRequirement(name = "Bearer Authentication")
public class WorkTypeController {

    private final WorkTypeService workTypeService;

    @GetMapping
    @Operation(
            summary = "Получить список типов работ",
            description = "🟡 **Доступ: Любой авторизованный пользователь** \n\n" +
                    "Возвращает справочник видов зуботехнических работ (услуг). Используется при заполнении нарядов-заказов и планировании этапов производства."
    )
    public ResponseEntity<List<WorkTypeDto>> getAll(@RequestParam(required = false) Boolean activeOnly) {
        return ResponseEntity.ok(workTypeService.getAll(activeOnly));
    }

    @PutMapping("{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Редактировать тип работы",
            description = "🛑 **Доступ: только ADMIN** \n\nИзменение наименования, базовых параметров или флага активности услуги."
    )
    public ResponseEntity<WorkTypeDto> update(@PathVariable UUID id, @Valid @RequestBody WorkTypeDto dto) {
        return ResponseEntity.ok(workTypeService.update(id, dto));
    }

    @DeleteMapping("{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Удалить тип работы",
            description = "🛑 **Доступ: только ADMIN** \n\nУдаление категории работы из справочника системных настроек."
    )
    public ResponseEntity<Void> deleteById(@PathVariable UUID id) {
        workTypeService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Создать тип работы",
            description = "🛑 **Доступ: только ADMIN** \n\nДобавление нового вида зуботехнической работы в справочник."
    )
    public ResponseEntity<WorkTypeDto> create(@Valid @RequestBody WorkTypeDto dto) {
        WorkTypeDto created = workTypeService.create(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}

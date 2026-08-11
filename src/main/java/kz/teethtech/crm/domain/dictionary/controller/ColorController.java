package kz.teethtech.crm.domain.dictionary.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.dictionary.dto.ColorDto;
import kz.teethtech.crm.domain.dictionary.service.ColorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("colors")
@RequiredArgsConstructor
@Tag(name = "5. Справочники Заказов", description = "Управление материалами, цветами, типами работ и статусами")
@SecurityRequirement(name = "Bearer Authentication")
public class ColorController {

    private final ColorService colorService;

    @GetMapping
    @Operation(
            summary = "Получить список цветов зубов",
            description = "🟡 **Доступ: Любой авторизованный пользователь** \n\nВозвращает справочник расцветок (например, шкала Vita). Используется при создании нарядов и отображении задач на производстве."
    )
    public ResponseEntity<List<ColorDto>> getAll(@RequestParam(required = false) Boolean activeOnly) {
        return ResponseEntity.ok(colorService.getAll(activeOnly));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Создать новый цвет",
            description = "🛑 **Доступ: только ADMIN** \n\nДобавление нового оттенка или новой шкалы расцветок в систему."
    )
    public ResponseEntity<ColorDto> create(@Valid @RequestBody ColorDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(colorService.create(dto));
    }

    @PutMapping("{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Редактировать цвет",
            description = "🛑 **Доступ: только ADMIN** \n\nИзменение названия, кода или флага активности существующего цвета."
    )
    public ResponseEntity<ColorDto> update(@PathVariable UUID id, @Valid @RequestBody ColorDto dto) {
        return ResponseEntity.ok(colorService.update(id, dto));
    }

    @DeleteMapping("{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Удалить цвет",
            description = "🛑 **Доступ: только ADMIN** \n\nУдаление цвета из справочника системных настроек."
    )
    public ResponseEntity<Void> deleteById(@PathVariable UUID id) {
        colorService.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
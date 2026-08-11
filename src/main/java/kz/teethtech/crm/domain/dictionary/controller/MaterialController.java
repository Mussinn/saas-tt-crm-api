package kz.teethtech.crm.domain.dictionary.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.dictionary.dto.MaterialCreateRequestDto;
import kz.teethtech.crm.domain.dictionary.dto.MaterialDto;
import kz.teethtech.crm.domain.dictionary.dto.MaterialUpdateRequestDto;
import kz.teethtech.crm.domain.dictionary.service.MaterialService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("materials")
@RequiredArgsConstructor
@Tag(name = "5. Справочники Заказов", description = "Управление материалами, цветами, типами работ и статусами")
@SecurityRequirement(name = "Bearer Authentication")
public class MaterialController {

    private final MaterialService materialService;

    @GetMapping
    @Operation(
            summary = "Список материалов",
            description = "🟡 **Доступ: Любой авторизованный пользователь** \n\n" +
                    "Возвращает материалы вместе с текущим остатком по связанной номенклатуре склада."
    )
    public ResponseEntity<List<MaterialDto>> getAll(
            @Parameter(description = "true — вернуть только активные материалы")
            @RequestParam(required = false) Boolean activeOnly) {
        return ResponseEntity.ok(materialService.getAll(activeOnly));
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Получить материал по ID",
            description = "🟡 **Доступ: Любой авторизованный пользователь**"
    )
    @ApiResponse(responseCode = "404", description = "Материал не найден")
    public ResponseEntity<MaterialDto> getById(
            @Parameter(description = "ID материала") @PathVariable UUID id) {
        return ResponseEntity.ok(materialService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Создать материал",
            description = "🛑 **Доступ: только ADMIN** \n\n" +
                    "Атомарно создаёт Material и связанную Nomenclature (с нулевым остатком) " +
                    "в одной транзакции. nomenclatureCode — будущий артикул складской позиции."
    )
    @ApiResponse(responseCode = "409", description = "Материал с таким именем или номенклатура с таким артикулом уже существуют")
    public ResponseEntity<MaterialDto> create(@Valid @RequestBody MaterialCreateRequestDto dto) {
        MaterialDto created = materialService.create(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Обновить материал",
            description = "🛑 **Доступ: только ADMIN** \n\n" +
                    "Частичное обновление (null-поля игнорируются). Изменение имени/единицы " +
                    "измерения автоматически синхронизируется со связанной номенклатурой."
    )
    @ApiResponse(responseCode = "404", description = "Материал не найден")
    public ResponseEntity<MaterialDto> update(
            @PathVariable UUID id,
            @Valid @RequestBody MaterialUpdateRequestDto dto) {
        return ResponseEntity.ok(materialService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Удалить материал",
            description = "🛑 **Доступ: только ADMIN** \n\n" +
                    "Мягкое удаление: материал и связанная номенклатура деактивируются, " +
                    "однако вся история остатков и движений (StockMovement) сохраняется в базе."
    )
    @ApiResponse(responseCode = "404", description = "Материал не найден")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        materialService.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
package kz.teethtech.crm.domain.warehouse.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.warehouse.dto.*;
import kz.teethtech.crm.domain.warehouse.service.InventoryCheckService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("inventory-checks")
@RequiredArgsConstructor
@Tag(
        name = "8. Склад и Инвентаризация",
        description = "Жизненный цикл инвентаризации управляется правилами из БД. " +
                "Статус с locksWarehouse=true блокирует обычные списания и возвраты."
)
@SecurityRequirement(name = "Bearer Authentication")
@PreAuthorize("hasAnyRole('ADMIN', 'STOREKEEPER')")
public class InventoryCheckController {

    private final InventoryCheckService inventoryCheckService;

    @PostMapping
    @Operation(
            summary = "Создать черновик инвентаризации",
            description = "🛑 **Доступ: ADMIN, STOREKEEPER** \n\n" +
                    "Фиксирует срез expectedQuantity по всем активным позициям. Документ создаётся в активном статусе с initial=true."
    )
    @ApiResponse(responseCode = "409", description = "Уже есть активная инвентаризация")
    public ResponseEntity<InventoryCheckDto> create(
            @Valid @RequestBody CreateInventoryCheckRequestDto dto,
            @Parameter(hidden = true) @AuthenticationPrincipal(expression = "id") UUID currentUserId) {
        InventoryCheckDto created = inventoryCheckService.createDraft(currentUserId, dto.comment());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}/items")
    @Operation(
            summary = "Получить список позиций инвентаризации",
            description = "🛑 **Доступ: ADMIN, STOREKEEPER** \n\n" +
                    "Возвращает постраничный список (Slice) всех позиций чек-листа."
    )
    public ResponseEntity<org.springframework.data.domain.Slice<InventoryCheckItemDto>> getCheckItems(
            @PathVariable UUID id,
            @org.springdoc.core.annotations.ParameterObject
            @org.springframework.data.web.PageableDefault(size = 50) org.springframework.data.domain.Pageable pageable) {
        return ResponseEntity.ok(inventoryCheckService.getCheckItems(id, pageable));
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Получить инвентаризацию по ID",
            description = "🛑 **Доступ: ADMIN, STOREKEEPER** \n\nВозвращает полную информацию о документе инвентаризации со списком позиций."
    )
    @ApiResponse(responseCode = "404", description = "Инвентаризация не найдена")
    public ResponseEntity<InventoryCheckDto> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(inventoryCheckService.getById(id));
    }

    @GetMapping
    @Operation(
            summary = "Получить список инвентаризаций",
            description = "🛑 **Доступ: ADMIN, STOREKEEPER** \n\nВыводит исторический список документов инвентаризации с опциональной фильтрацией по статусу."
    )
    public ResponseEntity<List<InventoryCheckDto>> getAll(
            @Parameter(description = "Фильтр по статусу документа")
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(inventoryCheckService.getAll(status));
    }

    @PostMapping("/{id}/start")
    @Operation(
            summary = "Начать процесс инвентаризации",
            description = "🛑 **Доступ: ADMIN, STOREKEEPER** \n\n" +
                    "Переводит документ из начального статуса в активный статус с locksWarehouse=true и allowsCounting=true. Складские операции блокируются."
    )
    @ApiResponse(responseCode = "409", description = "Неверный статус или уже есть активная инвентаризация")
    public ResponseEntity<InventoryCheckDto> start(@PathVariable UUID id) {
        return ResponseEntity.ok(inventoryCheckService.start(id));
    }

    @PatchMapping("/{id}/items/{itemId}")
    @Operation(
            summary = "Зафиксировать фактическое количество по позиции",
            description = "🛑 **Доступ: ADMIN, STOREKEEPER** \n\n" +
                    "Внесение фактического количества (пересчет) для одной конкретной строки номенклатуры. Метод работает точечно для экономии трафика."
    )
    @ApiResponse(responseCode = "409", description = "Текущий статус не разрешает ввод фактического количества")
    public ResponseEntity<Void> recordActualQuantity(
            @PathVariable UUID id,
            @PathVariable UUID itemId,
            @Valid @RequestBody RecordActualQuantityRequestDto dto) {
        inventoryCheckService.recordActualQuantity(id, itemId, dto.actualQuantity());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/complete")
    @Operation(
            summary = "Завершить и провести инвентаризацию",
            description = "🛑 **Доступ: ADMIN, STOREKEEPER** \n\n" +
                    "Переводит документ в настроенный завершающий статус. Рассчитывает излишки/недостачи, автоматически создает корректирующие движения настроенного типа и разблокирует склад."
    )
    @ApiResponse(responseCode = "409", description = "Статус не разрешает завершение либо не все позиции пересчитаны")
    public ResponseEntity<InventoryCheckDto> complete(@PathVariable UUID id) {
        return ResponseEntity.ok(inventoryCheckService.complete(id));
    }

    @PostMapping("/{id}/cancel")
    @Operation(
            summary = "Отменить инвентаризацию",
            description = "🛑 **Доступ: ADMIN, STOREKEEPER** \n\n" +
                    "Переводит документ в активный статус с marksCancelled=true. Снимает блокировку без корректировки остатков."
    )
    @ApiResponse(responseCode = "409", description = "Инвентаризация уже завершена")
    public ResponseEntity<InventoryCheckDto> cancel(@PathVariable UUID id) {
        return ResponseEntity.ok(inventoryCheckService.cancel(id));
    }
}

package kz.teethtech.crm.domain.workflow.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.workflow.dto.OrderStatusDto;
import kz.teethtech.crm.domain.workflow.service.OrderStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("order-statuses")
@RequiredArgsConstructor
@Tag(name = "5. Настройки Воркфлоу", description = "Управление глобальными статусами и этапами жизненного цикла нарядов")
@SecurityRequirement(name = "Bearer Authentication")
public class OrderStatusController {

    private final OrderStatusService orderStatusService;

    @GetMapping
    @Operation(
            summary = "Получить список всех статусов заказа",
            description = "🟡 **Доступ: Любой авторизованный пользователь** \n\n" +
                    "Возвращает отсортированный список этапов воркфлоу. Используется для построения колонок Канбан-доски и фильтров."
    )
    public ResponseEntity<List<OrderStatusDto>> getAll() {
        return ResponseEntity.ok(orderStatusService.getAllSorted());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Создать новый статус заказа",
            description = "🛑 **Доступ: ADMIN** \n\n" +
                    "Добавляет новый этап в глобальный воркфлоу лаборатории."
    )
    public ResponseEntity<OrderStatusDto> create(@Valid @RequestBody OrderStatusDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderStatusService.create(dto));
    }

    @PutMapping("{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Обновить существующий статус заказа",
            description = "🛑 **Доступ: ADMIN** \n\n" +
                    "Позволяет изменить название, цвет, сортировку или параметры существующего этапа воркфлоу."
    )
    @ApiResponse(responseCode = "404", description = "Статус с указанным ID не найден")
    public ResponseEntity<OrderStatusDto> update(
            @Parameter(description = "UUID изменяемого статуса") @PathVariable UUID id,
            @Valid @RequestBody OrderStatusDto dto) {
        return ResponseEntity.ok(orderStatusService.update(id, dto));
    }

    @DeleteMapping("{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Удалить статус заказа",
            description = "🛑 **Доступ: ADMIN** \n\n" +
                    "Удаляет этап из системы. ⚠️ **Внимание:** Перед удалением сервис должен проверять, нет ли активных заказов на данном этапе."
    )
    @ApiResponse(responseCode = "404", description = "Статус с указанным ID не найден")
    public ResponseEntity<Void> deleteById(
            @Parameter(description = "UUID удаляемого статуса") @PathVariable UUID id) {
        orderStatusService.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
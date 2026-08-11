package kz.teethtech.crm.domain.order.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import kz.teethtech.crm.domain.order.dto.*;
import kz.teethtech.crm.domain.order.service.OrderService;
import kz.teethtech.crm.domain.order.service.OrderTaskService;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("orders")
@RequiredArgsConstructor
@Tag(name = "6. Наряды и Заказы", description = "Управление зуботехническими нарядами-заказами и процессом их производства")
@SecurityRequirement(name = "Bearer Authentication")
public class OrderController {

    private final OrderService orderService;
    private final OrderTaskService orderTaskService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(
            summary = "Создать новый наряд-заказ",
            description = "🛑 **Доступ: ADMIN, DISPATCHER** \n\nПервичное заведение заказа, поступившего от клиники."
    )
    public ResponseEntity<OrderListResponseDto> createOrder(@RequestBody OrderCreateRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.createOrder(dto));
    }

    @GetMapping
    @Operation(
            summary = "Получить список активных заказов (Slice)",
            description = "🟡 **Доступ: Любой авторизованный пользователь** \n\nВыводит список всех заказов, находящихся в работе. Используется для общего мониторинга лаборатории."
    )
    public ResponseEntity<Slice<OrderListResponseDto>> getAllActiveOrder(
            @ParameterObject @PageableDefault(size = 10, page = 0, sort = "name") Pageable pageable
    ) {
        return ResponseEntity.ok(orderService.getAllActiveOrder(pageable));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(
            summary = "Редактировать параметры заказа",
            description = "🛑 **Доступ: ADMIN, DISPATCHER** \n\nИзменение клиники, врача, параметров зубов или материалов в заказе."
    )
    public ResponseEntity<OrderListResponseDto> update(
            @PathVariable UUID id,
            @RequestBody OrderUpdateRequestDto dto) {
        return ResponseEntity.ok(orderService.update(id, dto));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(
            summary = "Обновить общий статус заказа",
            description = "🛑 **Доступ: ADMIN, DISPATCHER** \n\nПереводит заказ на следующий глобальный этап жизненного цикла (например, из 'В работе' в 'Готов к отправке')."
    )
    public ResponseEntity<Void> updateStatus(@PathVariable UUID id) {
        orderService.updateStatus(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/kanban")
    @Operation(
            summary = "Получить Канбан-доску задач по заказу",
            description = "🟡 **Доступ: Любой авторизованный пользователь** \n\nВозвращает структуру колонок и карточек технологических этапов (моделирование, фрезеровка, нанесение керамики) для конкретного заказа."
    )
    public ResponseEntity<List<KanbanColumnDto>> getKanbanBoard(
            @PathVariable UUID id,
            @Parameter(hidden = true) @AuthenticationPrincipal(expression = "id") UUID currentUserId
    ) {
        return ResponseEntity.ok(orderTaskService.getOrderKanbanBoard(id, currentUserId));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Удалить заказ",
            description = "🛑 **Доступ: только ADMIN** \n\nДеструктивное действие. Полное удаление наряда-заказа из базы данных."
    )
    public ResponseEntity<Void> deleteById(@PathVariable UUID id) {
        orderService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

//    @PatchMapping("/{id}/deadline")
//    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
//    @Operation(summary = "Обновить дедлайн заказа", description = "🛑 **Доступ: ADMIN, DISPATCHER**")
//    public ResponseEntity<Void> updateDeadline(@PathVariable UUID id, @RequestBody Object dto) {
//
//    }
}
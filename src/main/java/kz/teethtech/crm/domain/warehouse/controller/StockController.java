package kz.teethtech.crm.domain.warehouse.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.warehouse.dto.*;
import kz.teethtech.crm.domain.warehouse.service.StockService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("stock")
@RequiredArgsConstructor
@Tag(
        name = "8. Склад и Инвентаризация",
        description = "Остатки, приход, расход и журнал движений. Поведение типов движений, " +
                "уровни остатков и блокировка во время инвентаризации управляются правилами из БД."
)
@SecurityRequirement(name = "Bearer Authentication")
public class StockController {

    private final StockService stockService;

    @GetMapping("/{nomenclatureId}/balance")
    @Operation(
            summary = "Получить текущий остаток по номенклатуре",
            description = "🟡 **Доступ: Любой авторизованный пользователь** \n\n" +
                    "Возвращает точное числовое значение текущего баланса конкретного материала на складе."
    )
    public ResponseEntity<BigDecimal> getBalance(
            @Parameter(description = "Уникальный UUID номенклатуры") @PathVariable UUID nomenclatureId) {
        return ResponseEntity.ok(stockService.getCurrentBalance(nomenclatureId));
    }

    @GetMapping("/overview")
    @Operation(
            summary = "Получить сводку по остаткам склада",
            description = "🟡 **Доступ: Любой авторизованный пользователь** \n\n" +
                    "Агрегирует данные для дашборда: карточки 'материалов в наличии', 'низкий остаток', а также таблицу " +
                    "с цветовыми статусами (Достаточно / На грани / Критично), рассчитанными относительно minStockLevel."
    )
    public ResponseEntity<StockOverviewDto> getOverview() {
        return ResponseEntity.ok(stockService.getOverview());
    }

    @GetMapping("/movements/recent")
    @Operation(
            summary = "Лента последних движений склада",
            description = "🟡 **Доступ: Любой авторизованный пользователь** \n\n" +
                    "Возвращает список последних приходов, списаний и корректировок (StockMovement), " +
                    "отсортированных по дате от самых свежих к более старым."
    )
    public ResponseEntity<List<StockMovementDto>> getRecentMovements(
            @Parameter(description = "Количество запрашиваемых записей логирования")
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(stockService.getRecentMovements(limit));
    }

    @PostMapping("/{nomenclatureId}/receive")
    @PreAuthorize("hasAnyRole('ADMIN', 'STOREKEEPER')")
    @Operation(
            summary = "Ручной приход материала (оприходование)",
            description = "🛑 **Доступ: ADMIN, STOREKEEPER** \n\n" +
                    "Поставка материалов на склад вне производственных задач (закупка, излишки). " +
                    "⚠️ **Не идемпотентно:** каждый повторный вызов эндпоинта будет увеличивать остаток на указанное количество."
    )
    @ApiResponse(responseCode = "404", description = "Номенклатурная позиция не найдена")
    public ResponseEntity<Void> receive(
            @PathVariable UUID nomenclatureId,
            @Valid @RequestBody ReceiveStockRequestDto dto) {
        // Передаем сгенерированный UUID операции для фиксации транзакции склада
        stockService.receive(nomenclatureId, dto.quantity(), dto.reason(), UUID.randomUUID());
        return ResponseEntity.noContent().build();
    }
}

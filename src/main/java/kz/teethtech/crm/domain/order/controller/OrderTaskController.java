package kz.teethtech.crm.domain.order.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.analytics.dto.DashboardFilterDto;
import kz.teethtech.crm.domain.analytics.dto.OrderTaskDashboardDto;
import kz.teethtech.crm.domain.order.dto.*;
import kz.teethtech.crm.domain.analytics.service.OrderTaskDashboardService;
import kz.teethtech.crm.domain.order.service.OrderTaskHistoryService;
import kz.teethtech.crm.domain.order.service.QualityIncidentService;
import kz.teethtech.crm.domain.order.service.OrderTaskService;
import kz.teethtech.crm.domain.warehouse.dto.TaskMaterialPlanItemDto;
import kz.teethtech.crm.domain.warehouse.dto.TaskStageMaterialUsageDto;
import kz.teethtech.crm.domain.warehouse.dto.TaskMaterialAccountingDto;
import kz.teethtech.crm.domain.warehouse.service.TaskStageMaterialUsageService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping({"/tasks", "/order-tasks"})
@RequiredArgsConstructor
@Tag(name = "6. Наряды и Заказы", description = "Управление зуботехническими нарядами-заказами и процессом их производства")
@SecurityRequirement(name = "Bearer Authentication")
public class OrderTaskController {

    private final OrderTaskService orderTaskService;
    private final OrderTaskHistoryService taskHistoryService;
    private final OrderTaskDashboardService dashboardService;
    private final QualityIncidentService qualityIncidentService;
    private final TaskStageMaterialUsageService stageMaterialUsageService;

    @GetMapping("/calendar/my")
    @Operation(
            summary = "Получить календарь задач текущего сотрудника",
            description = "Возвращает назначенные сотруднику задачи за указанный месяц, " +
                    "сгруппированные по сроку выполнения заказа. Данные загружаются одним запросом без N+1."
    )
    public ResponseEntity<EmployeeCalendarDto> getMyCalendar(
            @RequestParam int year,
            @RequestParam int month,
            @Parameter(hidden = true) @AuthenticationPrincipal(expression = "id") UUID currentUserId) {
        return ResponseEntity.ok(orderTaskService.getEmployeeCalendar(currentUserId, year, month));
    }

    @PatchMapping("/{taskId}/status")
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    @Operation(
            summary = "Обновить статус производственной задачи (этапа)",
            description = "🟡 **Доступ: Любой авторизованный пользователь** \n\n" +
                    "Используется техниками при перемещении карточек на Канбан-доске. Автоматически логирует исполнителя, совершившего действие, на основе JWT-токена."
    )
    public ResponseEntity<Void> updateTaskStatus(
            @PathVariable UUID taskId,
            @Valid @RequestBody UpdateTaskStatusRequest request,
            @Parameter(hidden = true) @AuthenticationPrincipal(expression = "id") UUID currentUserId) {
        orderTaskService.updateTaskStatus(taskId, request, currentUserId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{taskId}/material-plan")
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    @Operation(summary = "Материальный план задачи", description = "Возвращает неизменяемый снимок первоначального плана по всем компонентам рецепта.")
    public ResponseEntity<List<TaskMaterialPlanItemDto>> getMaterialPlan(@PathVariable UUID taskId) {
        return ResponseEntity.ok(stageMaterialUsageService.getMaterialPlan(taskId));
    }

    @GetMapping("/{taskId}/material-usages")
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    @Operation(summary = "История расхода материалов по этапам", description = "Показывает выдачу, полезный расход, потери и возврат для каждого перехода задачи.")
    public ResponseEntity<List<TaskStageMaterialUsageDto>> getMaterialUsages(@PathVariable UUID taskId) {
        return ResponseEntity.ok(stageMaterialUsageService.getHistory(taskId));
    }

    @GetMapping("/{taskId}/material-accounting")
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    @Operation(summary = "План/факт материальных расходов задачи")
    public ResponseEntity<TaskMaterialAccountingDto> getMaterialAccounting(@PathVariable UUID taskId) {
        return ResponseEntity.ok(stageMaterialUsageService.getAccounting(taskId));
    }

    @PostMapping("/{taskId}/return-for-rework")
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    @Operation(
            summary = "Вернуть задачу на переделку",
            description = "Создаёт инцидент качества, возвращает задачу на более ранний этап, " +
                    "назначает исполнителя и записывает смену статуса в историю одной транзакцией."
    )
    public ResponseEntity<QualityIncidentDto> returnForRework(
            @PathVariable UUID taskId,
            @Valid @RequestBody ReturnTaskForReworkRequestDto request,
            @Parameter(hidden = true) @AuthenticationPrincipal(expression = "id") UUID currentUserId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(qualityIncidentService.returnForRework(taskId, currentUserId, request));
    }

    @GetMapping("/{taskId}/rework-options")
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    @Operation(
            summary = "Получить варианты возврата задачи на переделку",
            description = "Возвращает более ранние производственные этапы текущего workflow и " +
                    "сотрудников с подходящей ролью для каждого этапа."
    )
    public ResponseEntity<List<ReworkOptionDto>> getReworkOptions(@PathVariable UUID taskId) {
        return ResponseEntity.ok(qualityIncidentService.getReworkOptions(taskId));
    }

    @PatchMapping("/{taskId}/assign/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(
            summary = "Назначить / переназначить ответственного техника",
            description = "🛑 **Доступ: ADMIN, DISPATCHER** \n\n" +
                    "Позволяет вручную переназначить исполняющего техника для задачи без смены её статуса."
    )
    public ResponseEntity<Void> assignTechnician(
            @PathVariable UUID taskId,
            @PathVariable UUID userId) {
        orderTaskService.assignTechnician(taskId, userId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(
            summary = "Добавить технологическую задачу в наряд",
            description = "🛑 **Доступ: ADMIN, DISPATCHER** \n\n" +
                    "Позволяет вручную расширить цепочку тех-этапов внутри конкретного заказа."
    )
    public ResponseEntity<UUID> create(@RequestBody OrderTaskCreateRequestDto taskDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderTaskService.create(taskDto));
    }

    @PatchMapping("/{taskId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(
            summary = "Обновить задачу наряда",
            description = "🛑 **Доступ: ADMIN, DISPATCHER** \n\n" +
                    "Частичное обновление задачи. Можно передать assignmentMode и statusAssignees " +
                    "для смены режима назначения / плана ответственных."
    )
    public ResponseEntity<Void> update(
            @PathVariable UUID taskId,
            @Valid @RequestBody OrderTaskUpdateRequestDto requestDto) {
        orderTaskService.update(taskId, requestDto);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{taskId}/materials")
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    @Operation(
            summary = "Изменить материалы доступной сотруднику задачи",
            description = "Заменяет полный список плановых материалов задачи. " +
                    "Доступ разрешён ADMIN, DISPATCHER, CHIEF_TECHNICIAN и текущему исполнителю задачи. " +
                    "После начала поэтапного учёта расхода изменение запрещено."
    )
    public ResponseEntity<Void> updateMaterials(
            @PathVariable UUID taskId,
            @Valid @RequestBody UpdateTaskMaterialsRequest request) {
        orderTaskService.updateMaterials(taskId, request.materialIds());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{taskId}/assignment")
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    @Operation(
            summary = "Получить режим назначения и план ответственных по статусам",
            description = "🟡 **Доступ: Любой авторизованный пользователь**"
    )
    public ResponseEntity<TaskAssignmentPlanDto> getAssignmentPlan(@PathVariable UUID taskId) {
        return ResponseEntity.ok(orderTaskService.getAssignmentPlan(taskId));
    }

    @PatchMapping("/{taskId}/assignment")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(
            summary = "Изменить режим назначения и план ответственных",
            description = "🛑 **Доступ: ADMIN, DISPATCHER** \n\n" +
                    "AUTO — очищает план и включает автоназначение.\n" +
                    "PREASSIGNED — частично обновляет только переданные в statusAssignees статусы."
    )
    public ResponseEntity<TaskAssignmentPlanDto> updateAssignmentPlan(
            @PathVariable UUID taskId,
            @Valid @RequestBody TaskAssignmentUpdateRequestDto request) {
        return ResponseEntity.ok(orderTaskService.updateAssignmentPlan(taskId, request));
    }

    @GetMapping("/{taskId}/history")
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    @Operation(
            summary = "Получить историю изменений задачи (аудит-лог)",
            description = "🟡 **Доступ: Любой авторизованный пользователь** \n\n" +
                    "Постраничный вывод логов жизненного цикла задачи: изменения статусов, временные метки и фиксация исполнителей."
    )
    public ResponseEntity<TaskHistorySliceDto> getTaskHistory(
            @PathVariable UUID taskId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        size = Math.min(size, 100);
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(taskHistoryService.getHistoryPage(taskId, pageable));
    }

    @GetMapping("/order/{orderId}/kanban/employee")
    @Operation(
            summary = "Получить 3-колоночную Канбан-доску, адаптированную под текущего сотрудника",
            description = "🟡 **Доступ: Любой авторизованный пользователь** \n\n" +
                    "Формирует персональный вид Канбан-доски из 3 столбцов: \n" +
                    "1. **PREVIOUS (Слева)** — входящие задачи или откаты на исправление.\n" +
                    "2. **CURRENT (В центре)** — задачи в ответственности текущего сотрудника.\n" +
                    "3. **NEXT (Справа)** — задачи, переданные на следующий технологический этап."
    )
    public ResponseEntity<EmployeeKanbanBoardDto> getEmployeeKanbanBoard(
            @PathVariable UUID orderId,
            @Parameter(hidden = true) @AuthenticationPrincipal(expression = "id") UUID currentUserId) {

        return ResponseEntity.ok(orderTaskService.getEmployeeKanbanBoard(orderId, currentUserId));
    }

    @GetMapping("/kanban/my")
    @Operation(
            summary = "Получить персональную 3-колоночную Канбан-доску текущего сотрудника",
            description = "🟡 **Доступ: Любой авторизованный пользователь** \n\n" +
                    "Формирует персональный фокус задач сотрудника по всей системе: \n" +
                    "1. **PREVIOUS (Слева)** — задачи на предыдущем шаге (на подходе или возвращенные на исправление).\n" +
                    "2. **CURRENT (В центре)** — задачи, находящиеся прямо сейчас в зоне ответственности мастера.\n" +
                    "3. **NEXT (Справа)** — задачи, переданные на следующий технологический этап."
    )
    public ResponseEntity<EmployeeKanbanBoardDto> getMyKanbanBoard(
            @Parameter(hidden = true) @AuthenticationPrincipal(expression = "id") UUID currentUserId) {

        return ResponseEntity.ok(orderTaskService.getEmployeeKanbanBoard(currentUserId));
    }

    @GetMapping("dashboard")
    @Operation(
            summary = "Получить сводный дэшборд задач заказов",
            description = "🟡 **Доступ: Любой авторизованный пользователь** \n\n" +
                    "Возвращает данные для Главного дэшборда: агрегированные метрики, задачи по этапам (Канбан), фильтры и список последних завершенных работ."
    )
    public ResponseEntity<OrderTaskDashboardDto> getDashboard(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String workTypeCode,
            @RequestParam(required = false) java.util.UUID statusId
    ) {
        DashboardFilterDto filter = new DashboardFilterDto(search, workTypeCode, statusId);
        return ResponseEntity.ok(dashboardService.getDashboard(filter));
    }

    @GetMapping("/{taskId}/assignees")
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    @Operation(summary = "Получить доступных исполнителей текущего этапа", description = "Возвращает сотрудников, роль которых разрешена текущим шагом workflow, вместе с данными для выбора на фронтенде.")
    public ResponseEntity<List<UserAssignmentDto>> getAssigneesForCurrentTask(@PathVariable UUID taskId) {
        return ResponseEntity.ok(orderTaskService.getEligibleAssigneesForTask(taskId));
    }

    @GetMapping("/{taskId}/next-step-assignees")
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    @Operation(summary = "Получить исполнителей следующего этапа", description = "Проверяет переход к nextStatusId по workflow задачи и возвращает сотрудников с требуемой ролью.")
    public ResponseEntity<List<UserAssignmentDto>> getAssigneesForNextStep(
            @PathVariable UUID taskId,
            @RequestParam UUID nextStatusId) {
        return ResponseEntity.ok(orderTaskService.getEligibleAssignees(taskId, nextStatusId));
    }

    @GetMapping("/work-types/{workTypeId}/assignable-statuses")
    @Operation(
            summary = "Промежуточные статусы workflow для предварительного назначения ответственных",
            description = "🟡 **Доступ: Любой авторизованный пользователь** \n\n" +
                    "Возвращает статусы (без стартового и финального), для которых при создании задачи " +
                    "в режиме PREASSIGNED нужно заранее указать ответственного. " +
                    "Для каждого статуса — подходящие сотрудники с нагрузкой."
    )
    public ResponseEntity<List<AssignableStatusDto>> getAssignableStatuses(
            @PathVariable UUID workTypeId) {
        return ResponseEntity.ok(orderTaskService.getAssignableStatusesForWorkType(workTypeId));
    }
}

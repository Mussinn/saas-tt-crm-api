package kz.teethtech.crm.domain.workflow.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import kz.teethtech.crm.domain.workflow.dto.OrderStatusDto;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.domain.workflow.service.WorkflowService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("workflow")
@RequiredArgsConstructor
@Tag(
        name = "4. Воркфлоу и Производство",
        description = "Операционное управление жизненным циклом заказов и переходами между технологическими этапами"
)
@SecurityRequirement(name = "Bearer Authentication")
public class WorkflowStepController {

    private final WorkflowService workflowService;

    @GetMapping("/statuses")
    @Operation(
            summary = "Получить упорядоченный список статусов воркфлоу",
            description = "🟡 **Доступ: Любой авторизованный пользователь** \n\n" +
                    "Возвращает все этапы жизненного цикла заказа, выстроенные в строгой технологической последовательности."
    )
    public ResponseEntity<List<OrderStatusDto>> getAllStatuses() {
        return ResponseEntity.ok(workflowService.getOrderedStatuses());
    }

    @GetMapping("/{workType}/available-transitions/{currentStatusId}")
    @Operation(
            summary = "Получить доступные переходы для текущего статуса",
            description = "🟡 **Доступ: Любой авторизованный пользователь (с фильтрацией по ролям)** \n\n" +
                    "Анализирует тип работы, текущую точку процесса и роли авторизованного сотрудника. " +
                    "Возвращает массив статусов, в которые данный пользователь имеет право перевести заказ в текущий момент времени."
    )
    public ResponseEntity<List<OrderStatus>> getAvailableTransitions(
            @Parameter(description = "Строковый идентификатор/код типа работы (например, CAD_CAM, ORTHODONTICS)")
            @PathVariable String workType,

            @Parameter(description = "UUID текущего статуса, в котором находится наряд")
            @PathVariable UUID currentStatusId,

            @Parameter(hidden = true) @AuthenticationPrincipal(expression = "id") UUID currentUserId) {
        return ResponseEntity.ok(workflowService.getAvailableTransitions(workType, currentStatusId, currentUserId));
    }
}

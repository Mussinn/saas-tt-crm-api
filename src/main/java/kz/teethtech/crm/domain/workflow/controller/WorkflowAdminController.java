package kz.teethtech.crm.domain.workflow.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.workflow.dto.WorkflowStepCreateRequest;
import kz.teethtech.crm.domain.workflow.dto.WorkflowStepResponse;
import kz.teethtech.crm.domain.workflow.dto.WorkTypeWorkflowCreateRequest;
import kz.teethtech.crm.domain.workflow.dto.WorkTypeWorkflowResponse;
import kz.teethtech.crm.domain.workflow.service.WorkflowAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/admin/workflow")
@RequiredArgsConstructor
@Tag(name = "5. Настройки Воркфлоу", description = "Управление глобальными статусами и этапами жизненного цикла нарядов")
@SecurityRequirement(name = "Bearer Authentication")
@PreAuthorize("hasAnyRole('ADMIN', 'CHIEF_TECHNICIAN')")
public class WorkflowAdminController {

    private final WorkflowAdminService workflowAdminService;

    @PostMapping("/work-types")
    @Operation(
            summary = "Атомарно создать вид работы со всей цепочкой workflow",
            description = "Принимает только промежуточные производственные этапы и создаёт вид работы, " +
                    "недостающие статусы и упорядоченные переходы одной транзакцией. " +
                    "Системные статусы TODO, WAITING_FOR_APPROVAL и ORDER_CLOSED backend добавляет автоматически. " +
                    "При ошибке ни одна часть настройки не сохраняется. Доступ: ADMIN, CHIEF_TECHNICIAN."
    )
    public ResponseEntity<WorkTypeWorkflowResponse> createWorkTypeWithWorkflow(
            @Valid @RequestBody WorkTypeWorkflowCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(workflowAdminService.createWorkTypeWithWorkflow(request));
    }

    @PostMapping("/steps")
    @Operation(
            summary = "Создать технологический шаг воркфлоу",
            description = "🛑 **Доступ: ADMIN, CHIEF_TECHNICIAN** \n\n" +
                    "Добавляет новый атомарный этап (например, 'Нанесение керамики', 'Спекание') в технологическую карту производства."
    )
    public ResponseEntity<WorkflowStepResponse> createStep(@Valid @RequestBody WorkflowStepCreateRequest request) {
        WorkflowStepResponse response = workflowAdminService.createStep(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @DeleteMapping("/steps/{id}")
    @Operation(
            summary = "Удалить технологический шаг",
            description = "🛑 **Доступ: ADMIN, CHIEF_TECHNICIAN** \n\n" +
                    "Удаляет выбранный шаг из шаблона процессов по его уникальному ID."
    )
    @ApiResponse(responseCode = "404", description = "Шаг воркфлоу не найден")
    public ResponseEntity<Void> deleteStep(
            @Parameter(description = "UUID удаляемого технологического шага") @PathVariable UUID id) {
        workflowAdminService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/steps")
    @Operation(
            summary = "Получить список шагов для типа работы",
            description = "🛑 **Доступ: ADMIN, CHIEF_TECHNICIAN** \n\n" +
                    "Возвращает настроенную цепочку производственных этапов, привязанных к конкретному типу конструкции (ортопедия, хирургические шаблоны и т.д.)."
    )
    public ResponseEntity<List<WorkflowStepResponse>> getSteps(
            @Parameter(description = "UUID типа работы/конструкции") @RequestParam UUID workTypeId) {
        return ResponseEntity.ok(workflowAdminService.getWorkflowStepsByWorkType(workTypeId));
    }
}

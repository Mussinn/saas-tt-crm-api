package kz.teethtech.crm.domain.workflow.service;

import kz.teethtech.crm.domain.workflow.dto.WorkflowStepCreateRequest;
import kz.teethtech.crm.domain.workflow.dto.WorkflowStepResponse;
import kz.teethtech.crm.domain.workflow.dto.WorkflowTemplateStageRequest;
import kz.teethtech.crm.domain.workflow.dto.WorkTypeWorkflowCreateRequest;
import kz.teethtech.crm.domain.workflow.dto.WorkTypeWorkflowResponse;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.domain.workflow.entity.WorkflowStep;
import kz.teethtech.crm.domain.dictionary.entity.WorkType;
import kz.teethtech.crm.domain.workflow.exception.WorkFlowNotFoundException;
import kz.teethtech.crm.domain.workflow.repository.OrderStatusRepository;
import kz.teethtech.crm.domain.workflow.repository.WorkflowStepRepository;
import kz.teethtech.crm.domain.dictionary.repository.WorkTypeRepository;
import kz.teethtech.crm.domain.identity.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WorkflowAdminService {

    private static final String TODO = "TODO";
    private static final String WAITING_FOR_APPROVAL = "WAITING_FOR_APPROVAL";
    private static final String ORDER_CLOSED = "ORDER_CLOSED";
    private static final String DISPATCHER_ROLE = "ROLE_DISPATCHER";
    private static final Set<String> SYSTEM_STATUS_CODES =
            Set.of(TODO, WAITING_FOR_APPROVAL, ORDER_CLOSED);

    private final WorkflowStepRepository workflowStepRepository;
    private final WorkTypeRepository workTypeRepository;
    private final OrderStatusRepository orderStatusRepository;
    private final RoleRepository roleRepository;

    @Transactional
    public WorkTypeWorkflowResponse createWorkTypeWithWorkflow(WorkTypeWorkflowCreateRequest request) {
        validateTemplate(request);
        String workTypeCode = normalizeCode(request.workTypeCode());
        if (workTypeRepository.existsByCode(workTypeCode)) {
            throw new IllegalStateException("Вид работы с кодом " + workTypeCode + " уже существует");
        }

        WorkType workType = new WorkType();
        workType.setCode(workTypeCode);
        workType.setName(request.workTypeName().trim());
        workType.setDescription(request.description());
        workType.setActive(true);
        workTypeRepository.save(workType);

        OrderStatus todo = requireSystemStatus(TODO, true, false, false);
        OrderStatus waitingForApproval =
                requireSystemStatus(WAITING_FOR_APPROVAL, false, false, true);
        OrderStatus orderClosed = requireSystemStatus(ORDER_CLOSED, false, true, false);

        List<OrderStatus> intermediateStatuses = new java.util.ArrayList<>();
        for (int index = 0; index < request.stages().size(); index++) {
            WorkflowTemplateStageRequest stage = request.stages().get(index);
            String statusCode = normalizeCode(stage.code());
            int statusSortOrder = index + 2;
            OrderStatus status = orderStatusRepository.findByCode(statusCode)
                    .map(this::validateIntermediateStatus)
                    .orElseGet(() -> createStatus(stage, statusCode, statusSortOrder));
            intermediateStatuses.add(status);
        }

        List<WorkflowStepResponse> responses = new java.util.ArrayList<>();
        responses.add(saveStep(
                workType,
                todo,
                intermediateStatuses.get(0),
                normalizeRole(request.stages().get(0).requiredRole()),
                1,
                false,
                false
        ));

        for (int index = 0; index < intermediateStatuses.size() - 1; index++) {
            WorkflowTemplateStageRequest currentStage = request.stages().get(index);
            WorkflowTemplateStageRequest nextStage = request.stages().get(index + 1);
            responses.add(saveStep(
                    workType,
                    intermediateStatuses.get(index),
                    intermediateStatuses.get(index + 1),
                    normalizeRole(nextStage.requiredRole()),
                    index + 2,
                    Boolean.TRUE.equals(currentStage.materialReportRequired()),
                    Boolean.TRUE.equals(currentStage.allowUnplannedMaterials())
            ));
        }

        int lastIndex = intermediateStatuses.size() - 1;
        WorkflowTemplateStageRequest lastStage = request.stages().get(lastIndex);
        responses.add(saveStep(
                workType,
                intermediateStatuses.get(lastIndex),
                waitingForApproval,
                normalizeRole(lastStage.requiredRole()),
                intermediateStatuses.size() + 1,
                Boolean.TRUE.equals(lastStage.materialReportRequired()),
                Boolean.TRUE.equals(lastStage.allowUnplannedMaterials())
        ));
        responses.add(saveStep(
                workType,
                waitingForApproval,
                orderClosed,
                DISPATCHER_ROLE,
                intermediateStatuses.size() + 2,
                false,
                false
        ));

        return new WorkTypeWorkflowResponse(workType.getId(), workType.getCode(), workType.getName(), responses);
    }

    private void validateTemplate(WorkTypeWorkflowCreateRequest request) {
        if (request.stages() == null || request.stages().isEmpty()) {
            throw new IllegalArgumentException("Workflow должен содержать минимум один промежуточный этап");
        }
        java.util.Set<String> codes = new java.util.HashSet<>();
        for (WorkflowTemplateStageRequest stage : request.stages()) {
            String code = normalizeCode(stage.code());
            if (SYSTEM_STATUS_CODES.contains(code)) {
                throw new IllegalArgumentException(
                        "Статус " + code + " является системным и добавляется backend автоматически");
            }
            if (!codes.add(code)) {
                throw new IllegalArgumentException("Код статуса повторяется: " + stage.code());
            }
            String role = normalizeRole(stage.requiredRole());
            if (roleRepository.findByCode(role).isEmpty()) {
                throw new IllegalArgumentException("Роль отсутствует в БД: " + role);
            }
        }
        if (roleRepository.findByCode(DISPATCHER_ROLE).isEmpty()) {
            throw new IllegalArgumentException("Роль отсутствует в БД: " + DISPATCHER_ROLE);
        }
    }

    private OrderStatus requireSystemStatus(
            String code,
            boolean initial,
            boolean terminal,
            boolean review
    ) {
        OrderStatus status = orderStatusRepository.findByCode(code)
                .orElseThrow(() -> new IllegalStateException("Обязательный системный статус отсутствует: " + code));
        if (status.isInitial() != initial || status.isTerminal() != terminal || status.isReview() != review) {
            throw new IllegalStateException("Некорректные системные флаги статуса " + code);
        }
        return status;
    }

    private OrderStatus validateIntermediateStatus(OrderStatus status) {
        if (status.isInitial() || status.isTerminal() || status.isReview()) {
            throw new IllegalArgumentException(
                    "Существующий статус " + status.getCode() + " не является промежуточным");
        }
        return status;
    }

    private OrderStatus createStatus(WorkflowTemplateStageRequest stage, String code, int sortOrder) {
        OrderStatus status = new OrderStatus();
        status.setCode(code);
        status.setName(stage.name().trim());
        status.setDescription(stage.description());
        status.setColorHex(stage.colorHex());
        status.setSortOrder(sortOrder);
        status.setInitial(false);
        status.setTerminal(false);
        status.setReview(false);
        return orderStatusRepository.save(status);
    }

    private WorkflowStepResponse saveStep(
            WorkType workType,
            OrderStatus fromStatus,
            OrderStatus toStatus,
            String requiredRole,
            int sortOrder,
            boolean materialReportRequired,
            boolean allowUnplannedMaterials
    ) {
        WorkflowStep step = WorkflowStep.builder()
                .workType(workType)
                .fromStatus(fromStatus)
                .toStatus(toStatus)
                .requiredRole(requiredRole)
                .sortOrder(sortOrder)
                .materialReportRequired(materialReportRequired)
                .allowUnplannedMaterials(allowUnplannedMaterials)
                .build();
        return mapToResponse(workflowStepRepository.save(step));
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_");
    }

    private String normalizeRole(String role) {
        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException("Для каждого перехода requiredRole обязателен");
        }
        String normalized = normalizeCode(role);
        return normalized.startsWith("ROLE_") ? normalized : "ROLE_" + normalized;
    }

    @Transactional
    public void deleteById(UUID id) {
        WorkflowStep step = workflowStepRepository.findById(id)
                .orElseThrow(() -> new WorkFlowNotFoundException(id));
        workflowStepRepository.delete(step);
    }

    @Transactional
    public WorkflowStepResponse createStep(WorkflowStepCreateRequest request) {

        if (request.fromStatusId().equals(request.toStatusId())) {
            throw new IllegalArgumentException("Начальный и целевой статусы не могут совпадать");
        }

        WorkType workType = workTypeRepository.findByIdAndDeletedAtIsNull(request.workTypeId())
                .orElseThrow(() -> new IllegalArgumentException("Указанный тип работы не найден"));

        OrderStatus fromStatus = orderStatusRepository.findById(request.fromStatusId())
                .orElseThrow(() -> new IllegalArgumentException("Начальный статус не найден"));

        OrderStatus toStatus = orderStatusRepository.findById(request.toStatusId())
                .orElseThrow(() -> new IllegalArgumentException("Целевой статус не найден"));

        boolean exists = workflowStepRepository.existsByWorkTypeAndFromStatusAndToStatusAndDeletedAtIsNull(
                workType, fromStatus, toStatus
        );
        if (exists) {
            throw new IllegalStateException("Такое правило перехода уже существует для данного типа работы");
        }

        String requiredRole = normalizeRole(request.requiredRole());
        if (roleRepository.findByCode(requiredRole).isEmpty()) {
            throw new IllegalArgumentException("Роль отсутствует в БД: " + requiredRole);
        }

        WorkflowStep step = WorkflowStep.builder()
                .workType(workType)
                .fromStatus(fromStatus)
                .toStatus(toStatus)
                .requiredRole(requiredRole)
                .sortOrder(request.sortOrder() != null ? request.sortOrder() : 0)
                .materialReportRequired(Boolean.TRUE.equals(request.materialReportRequired()))
                .allowUnplannedMaterials(Boolean.TRUE.equals(request.allowUnplannedMaterials()))
                .build();

        WorkflowStep savedStep = workflowStepRepository.save(step);

        return mapToResponse(savedStep);
    }

    @Transactional(readOnly = true)
    public List<WorkflowStepResponse> getWorkflowStepsByWorkType(UUID workTypeId) {
        return workflowStepRepository.findAllByWorkTypeIdWithRelations(workTypeId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private WorkflowStepResponse mapToResponse(WorkflowStep step) {
        return new WorkflowStepResponse(
                step.getId(),
                step.getWorkType().getId(),
                step.getWorkType().getName(),
                step.getFromStatus().getId(),
                step.getFromStatus().getCode(),
                step.getFromStatus().getName(),
                step.getToStatus().getId(),
                step.getToStatus().getCode(),
                step.getToStatus().getName(),
                step.getRequiredRole(),
                step.getSortOrder(),
                step.isMaterialReportRequired(),
                step.isAllowUnplannedMaterials()
        );
    }
}

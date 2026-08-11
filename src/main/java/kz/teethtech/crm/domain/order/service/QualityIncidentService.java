package kz.teethtech.crm.domain.order.service;

import kz.teethtech.crm.domain.analytics.dto.DashboardEventDto;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.identity.exception.UserNotFoundException;
import kz.teethtech.crm.domain.identity.repository.UserRepository;
import kz.teethtech.crm.domain.notification.service.NotificationService;
import kz.teethtech.crm.domain.order.dto.*;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.entity.QualityIncident;
import kz.teethtech.crm.domain.order.exception.InvalidAssignmentPlanException;
import kz.teethtech.crm.domain.order.exception.OrderTaskNotFoundException;
import kz.teethtech.crm.domain.order.repository.OrderTaskRepository;
import kz.teethtech.crm.domain.order.repository.QualityIncidentRepository;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.domain.workflow.entity.WorkflowStep;
import kz.teethtech.crm.domain.workflow.exception.InvalidStatusTransitionException;
import kz.teethtech.crm.domain.workflow.exception.OrderStatusNotFoundException;
import kz.teethtech.crm.domain.workflow.repository.OrderStatusRepository;
import kz.teethtech.crm.domain.workflow.repository.WorkflowStepRepository;
import kz.teethtech.crm.domain.warehouse.service.StockService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.CacheManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZonedDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QualityIncidentService {

    private final QualityIncidentRepository incidents;
    private final OrderTaskRepository tasks;
    private final UserRepository users;
    private final NotificationService notifications;
    private final OrderStatusRepository statuses;
    private final WorkflowStepRepository workflowSteps;
    private final ApplicationEventPublisher eventPublisher;
    private final CacheManager cacheManager;
    private final StockService stockService;

    @Transactional
    public QualityIncidentDto create(UUID taskId, UUID reporterId, QualityIncidentCreateDto request) {
        OrderTask task = findTask(taskId);
        User reporter = findUser(reporterId);
        User assignedTo = request.assignedTo() == null ? null : findUser(request.assignedTo());

        QualityIncident incident = createIncident(
                task, reporter, assignedTo,
                request.incidentType(), request.reasonCode(), request.description(),
                request.materialLossAmount(), request.salaryDeductionAmount()
        );
        notifyAssignee(incident);
        return dto(incident);
    }

    /**
     * Атомарно регистрирует брак и возвращает задачу на более ранний этап workflow.
     */
    @Transactional
    public QualityIncidentDto returnForRework(
            UUID taskId,
            UUID reporterId,
            ReturnTaskForReworkRequestDto request
    ) {
        OrderTask task = findTask(taskId);
        User reporter = findUser(reporterId);
        User assignedTo = findUser(request.assignedTo());
        OrderStatus oldStatus = task.getStatus();
        OrderStatus targetStatus = statuses.findById(request.targetStatusId())
                .orElseThrow(() -> new OrderStatusNotFoundException(request.targetStatusId()));

        List<WorkflowStep> steps = workflowSteps.findAllByWorkTypeIdWithRelations(task.getWorkType().getId());
        boolean targetBelongsToWorkflow = steps.stream().anyMatch(step ->
                step.getFromStatus().getId().equals(targetStatus.getId())
                        || step.getToStatus().getId().equals(targetStatus.getId()));
        int oldOrder = statusOrder(oldStatus, steps);
        int targetOrder = statusOrder(targetStatus, steps);
        if (!targetBelongsToWorkflow || targetOrder >= oldOrder) {
            throw new InvalidStatusTransitionException(oldStatus.getCode(), targetStatus.getCode());
        }

        String requiredRole = steps.stream()
                .filter(step -> step.getFromStatus().getId().equals(targetStatus.getId()))
                .min(Comparator.comparing(step -> step.getSortOrder() == null ? 0 : step.getSortOrder()))
                .map(WorkflowStep::getRequiredRole)
                .orElseGet(() -> steps.stream()
                        .filter(step -> step.getToStatus().getId().equals(targetStatus.getId()))
                        .findFirst()
                        .map(WorkflowStep::getRequiredRole)
                        .orElse(null));
        boolean hasRequiredRole = requiredRole == null || (assignedTo.getRoles() != null
                && assignedTo.getRoles().stream().anyMatch(role -> role.getCode().equals(requiredRole)));
        if (!hasRequiredRole) {
            throw new InvalidAssignmentPlanException(
                    "Сотрудник «" + assignedTo.getName() + "» не имеет роли " + requiredRole
                            + " для этапа «" + targetStatus.getName() + "»"
            );
        }

        QualityIncident incident = createIncident(
                task, reporter, assignedTo,
                request.incidentType(), request.reasonCode(), request.description(),
                request.materialLossAmount(), request.salaryDeductionAmount()
        );

        writeOffReworkMaterials(incident, request.stockWriteOffs());

        task.setStatus(targetStatus);
        task.setDentalTechnician(assignedTo);
        tasks.save(task);

        eventPublisher.publishEvent(new OrderTaskStatusChangedEvent(
                task,
                oldStatus.getCode(),
                targetStatus.getCode(),
                reporter.getId(),
                "Возврат на переделку: " + request.description()
        ));
        eventPublisher.publishEvent(new DashboardEventDto(
                "TASK_RETURNED_FOR_REWORK", task.getId(), targetStatus.getCode()
        ));
        if (cacheManager.getCache("analyticsCache") != null) {
            cacheManager.getCache("analyticsCache").evict("dashboard");
        }

        notifyAssignee(incident);
        return dto(incident);
    }

    @Transactional(readOnly = true)
    public List<ReworkOptionDto> getReworkOptions(UUID taskId) {
        OrderTask task = findTask(taskId);
        List<WorkflowStep> steps = workflowSteps.findAllByWorkTypeIdWithRelations(task.getWorkType().getId());
        int currentOrder = statusOrder(task.getStatus(), steps);

        Map<UUID, WorkflowStep> stepByStage = new LinkedHashMap<>();
        steps.stream()
                .sorted(Comparator.comparing(step -> step.getSortOrder() == null ? 0 : step.getSortOrder()))
                .forEach(step -> stepByStage.putIfAbsent(step.getFromStatus().getId(), step));

        return stepByStage.values().stream()
                .filter(step -> !step.getFromStatus().isInitial())
                .filter(step -> !step.getFromStatus().isTerminal())
                .filter(step -> statusOrder(step.getFromStatus(), steps) < currentOrder)
                .map(step -> {
                    OrderStatus status = step.getFromStatus();
                    List<UserAssignmentDto> eligible = users
                            .findUsersWithActiveTaskCountByRole(step.getRequiredRole())
                            .stream()
                            .map(row -> new UserAssignmentDto(
                                    ((User) row[0]).getId(),
                                    ((User) row[0]).getName(),
                                    (Long) row[1],
                                    false
                            ))
                            .sorted(Comparator.comparing(UserAssignmentDto::activeTaskCount))
                            .toList();
                    return new ReworkOptionDto(
                            status.getId(), status.getCode(), status.getName(), status.getSortOrder(),
                            step.getRequiredRole(), eligible
                    );
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<QualityIncidentDto> byTask(UUID taskId, Pageable pageable) {
        return incidents.findByTask_IdOrderByCreatedAtDesc(taskId, pageable).map(this::dto);
    }

    @Transactional
    public QualityIncidentDto resolve(UUID id, QualityIncidentResolveDto request) {
        QualityIncident incident = incidents.findById(id).orElseThrow();
        incident.setStatus("RESOLVED");
        incident.setResolvedAt(ZonedDateTime.now());
        incident.setResolutionComment(request.resolutionComment());
        return dto(incident);
    }

    private QualityIncident createIncident(
            OrderTask task,
            User reporter,
            User assignedTo,
            String incidentType,
            String reasonCode,
            String description,
            java.math.BigDecimal materialLossAmount,
            java.math.BigDecimal salaryDeductionAmount
    ) {
        QualityIncident incident = new QualityIncident();
        incident.setTask(task);
        incident.setReportedBy(reporter);
        incident.setAssignedTo(assignedTo);
        incident.setIncidentType(incidentType.trim().toUpperCase());
        incident.setReasonCode(reasonCode.trim().toUpperCase());
        incident.setDescription(description);
        incident.setMaterialLossAmount(materialLossAmount);
        incident.setSalaryDeductionAmount(salaryDeductionAmount);
        return incidents.save(incident);
    }

    private void writeOffReworkMaterials(
            QualityIncident incident,
            List<ReworkStockWriteOffDto> writeOffs
    ) {
        if (writeOffs == null || writeOffs.isEmpty()) {
            return;
        }

        Set<UUID> duplicatedNomenclatureIds = writeOffs.stream()
                .collect(Collectors.groupingBy(ReworkStockWriteOffDto::nomenclatureId, Collectors.counting()))
                .entrySet().stream()
                .filter(entry -> entry.getValue() > 1)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
        if (!duplicatedNomenclatureIds.isEmpty()) {
            throw new InvalidAssignmentPlanException(
                    "Одна номенклатура не должна повторяться в списке материалов для переделки"
            );
        }

        for (ReworkStockWriteOffDto writeOff : writeOffs) {
            stockService.writeOff(
                    writeOff.nomenclatureId(),
                    writeOff.quantity(),
                    "QUALITY_INCIDENT_REWORK",
                    incident.getId()
            );
        }
    }

    private int statusOrder(OrderStatus status, List<WorkflowStep> steps) {
        if (status.getSortOrder() != null) {
            return status.getSortOrder();
        }
        return steps.stream()
                .filter(step -> step.getFromStatus().getId().equals(status.getId())
                        || step.getToStatus().getId().equals(status.getId()))
                .map(WorkflowStep::getSortOrder)
                .filter(java.util.Objects::nonNull)
                .min(Integer::compareTo)
                .orElse(Integer.MAX_VALUE);
    }

    private OrderTask findTask(UUID taskId) {
        return tasks.findByIdWithWorkflowRelations(taskId)
                .orElseThrow(() -> new OrderTaskNotFoundException(taskId));
    }

    private User findUser(UUID userId) {
        return users.findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }

    private void notifyAssignee(QualityIncident incident) {
        User recipient = incident.getAssignedTo() != null
                ? incident.getAssignedTo()
                : incident.getTask().getDentalTechnician();
        if (recipient != null) {
            notifications.send(
                    recipient.getId(), "QUALITY_INCIDENT", "Зарегистрирован брак/переделка",
                    incident.getDescription(), "TASK", incident.getTask().getId()
            );
        }
    }

    private QualityIncidentDto dto(QualityIncident incident) {
        return new QualityIncidentDto(
                incident.getId(), incident.getTask().getId(), incident.getIncidentType(), incident.getStatus(),
                incident.getReasonCode(), incident.getDescription(), incident.getReportedBy().getId(),
                incident.getAssignedTo() == null ? null : incident.getAssignedTo().getId(),
                incident.getMaterialLossAmount(), incident.getSalaryDeductionAmount(), incident.getCreatedAt(),
                incident.getResolvedAt(), incident.getResolutionComment()
        );
    }
}

package kz.teethtech.crm.domain.order.service;

import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.identity.service.TaskAssignmentService;
import kz.teethtech.crm.domain.order.dto.OrderTaskStatusChangedEvent;
import kz.teethtech.crm.domain.order.dto.UpdateTaskStatusRequest;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.exception.OrderTaskNotFoundException;
import kz.teethtech.crm.domain.order.repository.OrderTaskRepository;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.domain.workflow.exception.InvalidStatusTransitionException;
import kz.teethtech.crm.domain.workflow.exception.OrderStatusNotFoundException;
import kz.teethtech.crm.domain.workflow.repository.OrderStatusRepository;
import kz.teethtech.crm.domain.workflow.repository.WorkflowStepRepository;
import kz.teethtech.crm.domain.workflow.service.WorkflowService;
import kz.teethtech.crm.domain.warehouse.service.TaskStageMaterialUsageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.CacheManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderTaskWorkflowService {

    private final OrderTaskRepository orderTaskRepository;
    private final OrderStatusRepository orderStatusRepository;
    private final WorkflowService workflowService;
    private final TaskAssignmentService taskAssignmentService;
    private final TaskStatusAssignmentService taskStatusAssignmentService;
    private final ApplicationEventPublisher eventPublisher;
    private final CacheManager cacheManager;
    private final WorkflowStepRepository workflowStepRepository;
    private final TaskStageMaterialUsageService stageMaterialUsageService;

    @Transactional
    public void updateTaskStatus(UUID taskId, UpdateTaskStatusRequest request, User user) {
        OrderTask task = orderTaskRepository.findByIdForWorkflowUpdate(taskId)
                .orElseThrow(() -> new OrderTaskNotFoundException(taskId));

        OrderStatus oldStatus = task.getStatus();
        OrderStatus nextStatus = orderStatusRepository.findById(request.nextStatusId())
                .orElseThrow(() -> new OrderStatusNotFoundException(request.nextStatusId()));

        String workTypeCode = task.getWorkType().getCode();

        if (!workflowService.isTransitionAllowed(workTypeCode, oldStatus.getId(), nextStatus.getId(), user.getRoles())) {
            throw new InvalidStatusTransitionException(oldStatus.getCode(), nextStatus.getCode());
        }

        var transition = workflowStepRepository
                .findByWorkType_CodeAndFromStatus_IdAndToStatus_Id(
                        workTypeCode, oldStatus.getId(), nextStatus.getId())
                .orElseThrow(() -> new InvalidStatusTransitionException(oldStatus.getCode(), nextStatus.getCode()));
        stageMaterialUsageService.recordForTransition(
                task, transition, user, request.materialReportId(), request.materialUsages());
        if (nextStatus.isTerminal()) {
            stageMaterialUsageService.finalizeTask(task);
        }

        task.setStatus(nextStatus);
        taskStatusAssignmentService
                .resolveAssigneeForTransition(
                        task,
                        oldStatus,
                        nextStatus,
                        request.assignedUserId(),
                        taskAssignmentService::findLeastLoadedEmployee
                )
                .ifPresent(task::setDentalTechnician);

        orderTaskRepository.save(task);

        eventPublisher.publishEvent(new OrderTaskStatusChangedEvent(
                task, oldStatus.getCode(), nextStatus.getCode(), user.getId(), request.comment()));

        Optional.ofNullable(cacheManager.getCache("analyticsCache"))
                .ifPresent(cache -> cache.evict("dashboard"));
    }
}

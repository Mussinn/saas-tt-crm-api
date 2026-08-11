package kz.teethtech.crm.domain.order.service;

import kz.teethtech.crm.domain.dictionary.entity.WorkType;
import kz.teethtech.crm.domain.identity.entity.Role;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.identity.service.TaskAssignmentService;
import kz.teethtech.crm.domain.order.dto.UpdateTaskStatusRequest;
import kz.teethtech.crm.domain.order.dto.OrderTaskStatusChangedEvent;
import kz.teethtech.crm.domain.order.entity.Order;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.enums.AssignmentMode;
import kz.teethtech.crm.domain.order.repository.OrderTaskRepository;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.domain.workflow.exception.InvalidStatusTransitionException;
import kz.teethtech.crm.domain.workflow.repository.OrderStatusRepository;
import kz.teethtech.crm.domain.workflow.repository.WorkflowStepRepository;
import kz.teethtech.crm.domain.workflow.entity.WorkflowStep;
import kz.teethtech.crm.domain.workflow.service.WorkflowService;
import kz.teethtech.crm.domain.warehouse.service.TaskStageMaterialUsageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderTaskWorkflowServiceTest {

    @Mock private OrderTaskRepository orderTaskRepository;
    @Mock private OrderStatusRepository orderStatusRepository;
    @Mock private WorkflowService workflowService;
    @Mock private TaskAssignmentService taskAssignmentService;
    @Mock private TaskStatusAssignmentService taskStatusAssignmentService;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private CacheManager cacheManager;
    @Mock private Cache cache;
    @Mock private WorkflowStepRepository workflowStepRepository;
    @Mock private TaskStageMaterialUsageService stageMaterialUsageService;

    @InjectMocks
    private OrderTaskWorkflowService service;

    @Test
    void updateTaskStatusUsesResolvedAssignee() {
        UUID taskId = UUID.randomUUID();
        UUID nextId = UUID.randomUUID();

        OrderStatus from = new OrderStatus();
        from.setId(UUID.randomUUID());
        from.setCode("TODO");
        OrderStatus to = new OrderStatus();
        to.setId(nextId);
        to.setCode("PLASTERING");

        WorkType wt = new WorkType();
        wt.setCode("PHYSICAL");

        Order order = new Order();
        order.setId(UUID.randomUUID());

        OrderTask task = new OrderTask();
        task.setId(taskId);
        task.setStatus(from);
        task.setWorkType(wt);
        task.setOrder(order);
        task.setAssignmentMode(AssignmentMode.AUTO);

        User actor = new User();
        actor.setId(UUID.randomUUID());
        Role role = new Role();
        role.setCode("ROLE_PLASTERER");
        actor.setRoles(Set.of(role));

        User assignee = new User();
        assignee.setId(UUID.randomUUID());

        when(orderTaskRepository.findByIdForWorkflowUpdate(taskId)).thenReturn(Optional.of(task));
        when(orderStatusRepository.findById(nextId)).thenReturn(Optional.of(to));
        when(workflowService.isTransitionAllowed(eq("PHYSICAL"), eq(from.getId()), eq(nextId), any()))
                .thenReturn(true);
        WorkflowStep transition = new WorkflowStep();
        transition.setId(UUID.randomUUID());
        when(workflowStepRepository.findByWorkType_CodeAndFromStatus_IdAndToStatus_Id(
                "PHYSICAL", from.getId(), nextId)).thenReturn(Optional.of(transition));
        when(taskStatusAssignmentService.resolveAssigneeForTransition(any(), any(), any(), any(), any()))
                .thenReturn(Optional.of(assignee));
        when(cacheManager.getCache("analyticsCache")).thenReturn(cache);

        service.updateTaskStatus(taskId, new UpdateTaskStatusRequest(nextId, "ok", null), actor);

        assertThat(task.getStatus()).isSameAs(to);
        assertThat(task.getDentalTechnician()).isSameAs(assignee);
        verify(orderTaskRepository).save(task);
        verify(eventPublisher).publishEvent(any(OrderTaskStatusChangedEvent.class));
    }

    @Test
    void updateTaskStatusRejectsIllegalTransition() {
        UUID taskId = UUID.randomUUID();
        UUID nextId = UUID.randomUUID();
        OrderStatus from = new OrderStatus();
        from.setId(UUID.randomUUID());
        from.setCode("TODO");
        OrderStatus to = new OrderStatus();
        to.setId(nextId);
        to.setCode("CERAMICS");

        WorkType wt = new WorkType();
        wt.setCode("PHYSICAL");
        OrderTask task = new OrderTask();
        task.setStatus(from);
        task.setWorkType(wt);

        User actor = new User();
        actor.setRoles(Set.of());

        when(orderTaskRepository.findByIdForWorkflowUpdate(taskId)).thenReturn(Optional.of(task));
        when(orderStatusRepository.findById(nextId)).thenReturn(Optional.of(to));
        when(workflowService.isTransitionAllowed(any(), any(), any(), any())).thenReturn(false);

        assertThatThrownBy(() -> service.updateTaskStatus(
                taskId, new UpdateTaskStatusRequest(nextId, null, null), actor))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }
}

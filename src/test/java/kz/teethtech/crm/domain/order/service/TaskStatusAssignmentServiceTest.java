package kz.teethtech.crm.domain.order.service;

import kz.teethtech.crm.domain.dictionary.entity.WorkType;
import kz.teethtech.crm.domain.dictionary.exception.DictionaryEntityNotFoundException;
import kz.teethtech.crm.domain.dictionary.repository.WorkTypeRepository;
import kz.teethtech.crm.domain.identity.entity.Role;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.identity.repository.UserRepository;
import kz.teethtech.crm.domain.order.dto.AssignableStatusDto;
import kz.teethtech.crm.domain.order.dto.StatusAssigneeRequestDto;
import kz.teethtech.crm.domain.order.dto.TaskAssignmentPlanDto;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.entity.OrderTaskStatusAssignee;
import kz.teethtech.crm.domain.order.enums.AssignmentMode;
import kz.teethtech.crm.domain.order.exception.InvalidAssignmentPlanException;
import kz.teethtech.crm.domain.order.repository.OrderTaskStatusAssigneeRepository;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.domain.workflow.entity.WorkflowStep;
import kz.teethtech.crm.domain.workflow.repository.OrderStatusRepository;
import kz.teethtech.crm.domain.workflow.repository.WorkflowStepRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskStatusAssignmentServiceTest {

    @Mock private WorkflowStepRepository workflowStepRepository;
    @Mock private WorkTypeRepository workTypeRepository;
    @Mock private UserRepository userRepository;
    @Mock private OrderStatusRepository orderStatusRepository;
    @Mock private OrderTaskStatusAssigneeRepository statusAssigneeRepository;

    @InjectMocks
    private TaskStatusAssignmentService service;

    private UUID workTypeId;
    private UUID plasterId;
    private UUID closedId;
    private UUID todoId;
    private OrderStatus plaster;
    private OrderStatus closed;
    private OrderStatus todo;
    private WorkType workType;

    @BeforeEach
    void setUp() {
        workTypeId = UUID.randomUUID();
        plasterId = UUID.randomUUID();
        closedId = UUID.randomUUID();
        todoId = UUID.randomUUID();

        todo = status(todoId, "TODO", "New", 1);
        plaster = status(plasterId, "PLASTERING", "Гипсовка", 2);
        closed = status(closedId, "ORDER_CLOSED", "Done", 3);

        workType = new WorkType();
        workType.setId(workTypeId);
        workType.setCode("PHYSICAL");
    }

    @Test
    void resolveAssignableStatusIdsExcludesTerminal() {
        WorkflowStep s1 = step(todo, plaster, "ROLE_DISPATCHER", 1);
        WorkflowStep s2 = step(plaster, closed, "ROLE_PLASTERER", 2);

        Set<UUID> assignable = service.resolveAssignableStatusIds(List.of(s1, s2));
        assertThat(assignable).containsExactly(plasterId);
    }

    @Test
    void getAssignableStatuses() {
        when(workTypeRepository.existsById(workTypeId)).thenReturn(true);
        WorkflowStep s1 = step(todo, plaster, "ROLE_DISPATCHER", 1);
        WorkflowStep s2 = step(plaster, closed, "ROLE_PLASTERER", 2);
        when(workflowStepRepository.findAllByWorkTypeIdWithRelations(workTypeId))
                .thenReturn(List.of(s1, s2));
        when(userRepository.findUsersWithActiveTaskCountByRole("ROLE_PLASTERER"))
                .thenReturn(List.of());

        List<AssignableStatusDto> result = service.getAssignableStatuses(workTypeId);
        assertThat(result).hasSize(1);
        assertThat(result.get(0).statusId()).isEqualTo(plasterId);
        assertThat(result.get(0).requiredRole()).isEqualTo("ROLE_PLASTERER");
    }

    @Test
    void getAssignableStatusesMissingWorkType() {
        when(workTypeRepository.existsById(workTypeId)).thenReturn(false);
        assertThatThrownBy(() -> service.getAssignableStatuses(workTypeId))
                .isInstanceOf(DictionaryEntityNotFoundException.class);
    }

    @Test
    void applyAutoClearsNothingAndSetsMode() {
        OrderTask task = new OrderTask();
        task.setWorkType(workType);
        service.applyAssignmentPlan(task, AssignmentMode.AUTO, null);
        assertThat(task.getAssignmentMode()).isEqualTo(AssignmentMode.AUTO);
        assertThat(task.getStatusAssignees()).isEmpty();
    }

    @Test
    void applyPreassignedSuccess() {
        User user = plasterUser();
        OrderTask task = new OrderTask();
        task.setWorkType(workType);

        when(workTypeRepository.existsById(workTypeId)).thenReturn(true);
        when(workflowStepRepository.findAllByWorkTypeIdWithRelations(workTypeId))
                .thenReturn(List.of(step(todo, plaster, "ROLE_DISPATCHER", 1), step(plaster, closed, "ROLE_PLASTERER", 2)));
        when(userRepository.findUsersWithActiveTaskCountByRole("ROLE_PLASTERER")).thenReturn(List.of());
        when(orderStatusRepository.findAllById(any())).thenReturn(List.of(plaster));
        when(userRepository.findAllById(any())).thenReturn(List.of(user));

        service.applyAssignmentPlan(task, AssignmentMode.PREASSIGNED,
                List.of(new StatusAssigneeRequestDto(plasterId, user.getId())));

        assertThat(task.getAssignmentMode()).isEqualTo(AssignmentMode.PREASSIGNED);
        assertThat(task.getStatusAssignees()).hasSize(1);
    }

    @Test
    void applyPreassignedMissingAssigneeThrows() {
        OrderTask task = new OrderTask();
        task.setWorkType(workType);
        when(workTypeRepository.existsById(workTypeId)).thenReturn(true);
        when(workflowStepRepository.findAllByWorkTypeIdWithRelations(workTypeId))
                .thenReturn(List.of(step(todo, plaster, "ROLE_DISPATCHER", 1), step(plaster, closed, "ROLE_PLASTERER", 2)));
        when(userRepository.findUsersWithActiveTaskCountByRole("ROLE_PLASTERER")).thenReturn(List.of());

        assertThatThrownBy(() -> service.applyAssignmentPlan(task, AssignmentMode.PREASSIGNED, List.of()))
                .isInstanceOf(InvalidAssignmentPlanException.class);
    }

    @Test
    void applyPreassignedWrongRoleThrows() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setName("Wrong");
        Role role = new Role();
        role.setCode("ROLE_ADMIN");
        user.setRoles(Set.of(role));

        OrderTask task = new OrderTask();
        task.setWorkType(workType);
        when(workTypeRepository.existsById(workTypeId)).thenReturn(true);
        when(workflowStepRepository.findAllByWorkTypeIdWithRelations(workTypeId))
                .thenReturn(List.of(step(todo, plaster, "ROLE_DISPATCHER", 1), step(plaster, closed, "ROLE_PLASTERER", 2)));
        when(userRepository.findUsersWithActiveTaskCountByRole("ROLE_PLASTERER")).thenReturn(List.of());
        when(orderStatusRepository.findAllById(any())).thenReturn(List.of(plaster));
        when(userRepository.findAllById(any())).thenReturn(List.of(user));

        assertThatThrownBy(() -> service.applyAssignmentPlan(task, AssignmentMode.PREASSIGNED,
                List.of(new StatusAssigneeRequestDto(plasterId, user.getId()))))
                .isInstanceOf(InvalidAssignmentPlanException.class)
                .hasMessageContaining("не имеет роли");
    }

    @Test
    void updatePreassignedChangesOnlyProvidedAssignee() {
        User oldUser = plasterUser();
        User newUser = plasterUser();
        OrderTask task = new OrderTask();
        task.setWorkType(workType);
        task.setAssignmentMode(AssignmentMode.PREASSIGNED);

        OrderTaskStatusAssignee existing = new OrderTaskStatusAssignee();
        existing.setStatus(plaster);
        existing.setUser(oldUser);
        task.addStatusAssignee(existing);

        when(workTypeRepository.existsById(workTypeId)).thenReturn(true);
        when(workflowStepRepository.findAllByWorkTypeIdWithRelations(workTypeId))
                .thenReturn(List.of(step(todo, plaster, "ROLE_DISPATCHER", 1),
                        step(plaster, closed, "ROLE_PLASTERER", 2)));
        when(userRepository.findUsersWithActiveTaskCountByRole("ROLE_PLASTERER")).thenReturn(List.of());
        when(orderStatusRepository.findAllById(any())).thenReturn(List.of(plaster));
        when(userRepository.findAllById(any())).thenReturn(List.of(newUser));
        when(statusAssigneeRepository.findAllByOrderTaskId(task.getId())).thenReturn(List.of(existing));

        service.updateAssignmentPlan(task, AssignmentMode.PREASSIGNED,
                List.of(new StatusAssigneeRequestDto(plasterId, newUser.getId())));

        assertThat(task.getStatusAssignees()).containsExactly(existing);
        assertThat(existing.getUser()).isSameAs(newUser);
    }

    @Test
    void resolveAssigneeOrderExplicitThenPlannedThenAuto() {
        OrderTask task = new OrderTask();
        task.setId(UUID.randomUUID());
        task.setWorkType(workType);
        task.setAssignmentMode(AssignmentMode.PREASSIGNED);

        User explicit = new User();
        explicit.setId(UUID.randomUUID());
        when(userRepository.findById(explicit.getId())).thenReturn(Optional.of(explicit));

        assertThat(service.resolveAssigneeForTransition(task, todo, plaster, explicit.getId(), r -> null))
                .contains(explicit);

        User planned = new User();
        planned.setId(UUID.randomUUID());
        OrderTaskStatusAssignee assignee = new OrderTaskStatusAssignee();
        assignee.setUser(planned);
        when(statusAssigneeRepository.findByOrderTaskIdAndStatusId(task.getId(), plasterId))
                .thenReturn(Optional.of(assignee));

        assertThat(service.resolveAssigneeForTransition(task, todo, plaster, null, r -> null))
                .contains(planned);

        task.setAssignmentMode(AssignmentMode.AUTO);
        User auto = new User();
        auto.setId(UUID.randomUUID());
        when(workflowStepRepository.findByWorkType_CodeAndFromStatus_IdAndToStatus_Id(
                "PHYSICAL", todoId, plasterId))
                .thenReturn(Optional.of(step(todo, plaster, "ROLE_PLASTERER", 1)));

        assertThat(service.resolveAssigneeForTransition(task, todo, plaster, null, r -> auto))
                .contains(auto);
    }

    @Test
    void getAssignmentPlanMapsAssignees() {
        OrderTask task = new OrderTask();
        task.setId(UUID.randomUUID());
        task.setAssignmentMode(AssignmentMode.PREASSIGNED);

        User user = plasterUser();
        OrderTaskStatusAssignee a = new OrderTaskStatusAssignee();
        a.setStatus(plaster);
        a.setUser(user);
        when(statusAssigneeRepository.findAllByOrderTaskId(task.getId())).thenReturn(List.of(a));

        TaskAssignmentPlanDto plan = service.getAssignmentPlan(task);
        assertThat(plan.assignmentMode()).isEqualTo(AssignmentMode.PREASSIGNED);
        assertThat(plan.statusAssignees()).hasSize(1);
        assertThat(plan.statusAssignees().get(0).userId()).isEqualTo(user.getId());
    }

    private User plasterUser() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setName("Гипсовщик");
        Role role = new Role();
        role.setCode("ROLE_PLASTERER");
        user.setRoles(Set.of(role));
        return user;
    }

    private OrderStatus status(UUID id, String code, String name, int order) {
        OrderStatus s = new OrderStatus();
        s.setId(id);
        s.setCode(code);
        s.setName(name);
        s.setSortOrder(order);
        return s;
    }

    private WorkflowStep step(OrderStatus from, OrderStatus to, String role, int order) {
        WorkflowStep step = new WorkflowStep();
        step.setFromStatus(from);
        step.setToStatus(to);
        step.setRequiredRole(role);
        step.setSortOrder(order);
        step.setWorkType(workType);
        return step;
    }
}

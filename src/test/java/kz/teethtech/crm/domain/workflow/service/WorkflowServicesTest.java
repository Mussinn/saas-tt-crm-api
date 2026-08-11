package kz.teethtech.crm.domain.workflow.service;

import kz.teethtech.crm.domain.identity.entity.Role;
import kz.teethtech.crm.domain.workflow.dto.OrderStatusDto;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.domain.workflow.entity.WorkflowStep;
import kz.teethtech.crm.domain.workflow.exception.OrderStatusAlreadyExistsException;
import kz.teethtech.crm.domain.workflow.exception.OrderStatusNotFoundException;
import kz.teethtech.crm.domain.workflow.repository.OrderStatusRepository;
import kz.teethtech.crm.domain.workflow.repository.WorkflowStepRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkflowServicesTest {

    @Mock private WorkflowStepRepository workflowStepRepository;
    @Mock private OrderStatusRepository orderStatusRepository;

    @InjectMocks private WorkflowService workflowService;
    @InjectMocks private OrderStatusService orderStatusService;

    @Test
    void transitionAllowedWhenRoleMatches() {
        UUID from = UUID.randomUUID();
        UUID to = UUID.randomUUID();
        WorkflowStep step = new WorkflowStep();
        step.setRequiredRole("ROLE_PLASTERER");
        when(workflowStepRepository.findByWorkType_CodeAndFromStatus_IdAndToStatus_Id("PHYSICAL", from, to))
                .thenReturn(Optional.of(step));

        Role role = new Role();
        role.setCode("ROLE_PLASTERER");
        assertThat(workflowService.isTransitionAllowed("PHYSICAL", from, to, Set.of(role))).isTrue();
    }

    @Test
    void transitionDeniedWhenRoleMismatchOrMissing() {
        UUID from = UUID.randomUUID();
        UUID to = UUID.randomUUID();
        when(workflowStepRepository.findByWorkType_CodeAndFromStatus_IdAndToStatus_Id("PHYSICAL", from, to))
                .thenReturn(Optional.empty());
        assertThat(workflowService.isTransitionAllowed("PHYSICAL", from, to, Set.of())).isFalse();

        WorkflowStep step = new WorkflowStep();
        step.setRequiredRole("ROLE_ADMIN");
        when(workflowStepRepository.findByWorkType_CodeAndFromStatus_IdAndToStatus_Id("PHYSICAL", from, to))
                .thenReturn(Optional.of(step));
        Role role = new Role();
        role.setCode("ROLE_PLASTERER");
        assertThat(workflowService.isTransitionAllowed("PHYSICAL", from, to, Set.of(role))).isFalse();
    }

    @Test
    void requiredRoleForStatusFromIncomingStep() {
        UUID statusId = UUID.randomUUID();
        WorkflowStep step = new WorkflowStep();
        step.setRequiredRole("ROLE_SCANNER");
        when(workflowStepRepository.findIncomingSteps("PHYSICAL", statusId)).thenReturn(List.of(step));

        assertThat(workflowService.getRequiredRoleForStatus("PHYSICAL", statusId))
                .contains("ROLE_SCANNER");
    }

    @Test
    void getRequiredRoleForTransition() {
        UUID from = UUID.randomUUID();
        UUID to = UUID.randomUUID();
        WorkflowStep step = new WorkflowStep();
        step.setRequiredRole("ROLE_OPERATOR");
        when(workflowStepRepository.findByWorkType_CodeAndFromStatus_IdAndToStatus_Id("ELECTRONIC", from, to))
                .thenReturn(Optional.of(step));
        assertThat(workflowService.getRequiredRoleForTransition("ELECTRONIC", from, to))
                .isEqualTo("ROLE_OPERATOR");
    }

    @Test
    void orderStatusCrud() {
        when(orderStatusRepository.existsByName("Гипсовка")).thenReturn(false);
        when(orderStatusRepository.save(any(OrderStatus.class))).thenAnswer(inv -> {
            OrderStatus s = inv.getArgument(0);
            s.setId(UUID.randomUUID());
            return s;
        });

        OrderStatusDto created = orderStatusService.create(
                new OrderStatusDto(null, "PLASTERING", "Гипсовка", "d", 2, "#fff"));
        assertThat(created.name()).isEqualTo("Гипсовка");

        UUID id = UUID.randomUUID();
        OrderStatus existing = new OrderStatus();
        existing.setId(id);
        existing.setCode("PLASTERING");
        existing.setName("Old");
        when(orderStatusRepository.findById(id)).thenReturn(Optional.of(existing));

        OrderStatusDto updated = orderStatusService.update(
                id, new OrderStatusDto(id, "PLASTERING", "New", "d", 3, "#000"));
        assertThat(updated.name()).isEqualTo("New");
        assertThat(updated.sortOrder()).isEqualTo(3);

        orderStatusService.deleteById(id);
    }

    @Test
    void orderStatusDuplicateAndNotFound() {
        when(orderStatusRepository.existsByName("X")).thenReturn(true);
        assertThatThrownBy(() -> orderStatusService.create(
                new OrderStatusDto(null, "X", "X", null, 1, null)))
                .isInstanceOf(OrderStatusAlreadyExistsException.class);

        UUID id = UUID.randomUUID();
        when(orderStatusRepository.findById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> orderStatusService.deleteById(id))
                .isInstanceOf(OrderStatusNotFoundException.class);
    }

    @Test
    void getAllSortedMapsDtos() {
        OrderStatus s = new OrderStatus();
        s.setId(UUID.randomUUID());
        s.setCode("TODO");
        s.setName("New");
        s.setSortOrder(1);
        when(orderStatusRepository.findAllByOrderBySortOrderAsc()).thenReturn(List.of(s));
        assertThat(orderStatusService.getAllSorted()).hasSize(1);
    }
}

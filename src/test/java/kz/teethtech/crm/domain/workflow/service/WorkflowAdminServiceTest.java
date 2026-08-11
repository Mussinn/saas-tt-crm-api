package kz.teethtech.crm.domain.workflow.service;

import kz.teethtech.crm.domain.dictionary.entity.WorkType;
import kz.teethtech.crm.domain.dictionary.repository.WorkTypeRepository;
import kz.teethtech.crm.domain.identity.entity.Role;
import kz.teethtech.crm.domain.identity.repository.RoleRepository;
import kz.teethtech.crm.domain.workflow.dto.WorkTypeWorkflowCreateRequest;
import kz.teethtech.crm.domain.workflow.dto.WorkflowTemplateStageRequest;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.domain.workflow.entity.WorkflowStep;
import kz.teethtech.crm.domain.workflow.repository.OrderStatusRepository;
import kz.teethtech.crm.domain.workflow.repository.WorkflowStepRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkflowAdminServiceTest {

    @Mock private WorkflowStepRepository workflowStepRepository;
    @Mock private WorkTypeRepository workTypeRepository;
    @Mock private OrderStatusRepository orderStatusRepository;
    @Mock private RoleRepository roleRepository;

    @InjectMocks private WorkflowAdminService service;

    @Test
    void createsRequiredSystemTransitionsAroundIntermediateStages() {
        OrderStatus todo = status("TODO", true, false, false);
        OrderStatus waiting = status("WAITING_FOR_APPROVAL", false, false, true);
        OrderStatus closed = status("ORDER_CLOSED", false, true, false);
        OrderStatus modeling = status("MODELING", false, false, false);
        OrderStatus milling = status("MILLING", false, false, false);

        when(workTypeRepository.existsByCode("ZIRCON_CROWN")).thenReturn(false);
        when(workTypeRepository.save(any(WorkType.class))).thenAnswer(invocation -> {
            WorkType workType = invocation.getArgument(0);
            workType.setId(UUID.randomUUID());
            return workType;
        });
        when(orderStatusRepository.findByCode("TODO")).thenReturn(Optional.of(todo));
        when(orderStatusRepository.findByCode("WAITING_FOR_APPROVAL")).thenReturn(Optional.of(waiting));
        when(orderStatusRepository.findByCode("ORDER_CLOSED")).thenReturn(Optional.of(closed));
        when(orderStatusRepository.findByCode("MODELING")).thenReturn(Optional.of(modeling));
        when(orderStatusRepository.findByCode("MILLING")).thenReturn(Optional.of(milling));
        when(roleRepository.findByCode("ROLE_MODELER")).thenReturn(Optional.of(role("ROLE_MODELER")));
        when(roleRepository.findByCode("ROLE_OPERATOR")).thenReturn(Optional.of(role("ROLE_OPERATOR")));
        when(roleRepository.findByCode("ROLE_DISPATCHER")).thenReturn(Optional.of(role("ROLE_DISPATCHER")));
        when(workflowStepRepository.save(any(WorkflowStep.class))).thenAnswer(invocation -> {
            WorkflowStep step = invocation.getArgument(0);
            step.setId(UUID.randomUUID());
            return step;
        });

        var response = service.createWorkTypeWithWorkflow(new WorkTypeWorkflowCreateRequest(
                "zircon crown",
                "Циркониевая коронка",
                null,
                List.of(
                        new WorkflowTemplateStageRequest(
                                "MODELING", "Моделирование", null, "#22C55E",
                                "ROLE_MODELER", false, false),
                        new WorkflowTemplateStageRequest(
                                "MILLING", "Фрезеровка", null, "#0891B2",
                                "ROLE_OPERATOR", true, false)
                )
        ));

        ArgumentCaptor<WorkflowStep> captor = ArgumentCaptor.forClass(WorkflowStep.class);
        verify(workflowStepRepository, org.mockito.Mockito.times(4)).save(captor.capture());
        List<WorkflowStep> steps = captor.getAllValues();

        assertThat(response.steps()).hasSize(4);
        assertThat(steps)
                .extracting(
                        step -> step.getFromStatus().getCode(),
                        step -> step.getToStatus().getCode(),
                        WorkflowStep::getRequiredRole,
                        WorkflowStep::getSortOrder
                )
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("TODO", "MODELING", "ROLE_MODELER", 1),
                        org.assertj.core.groups.Tuple.tuple("MODELING", "MILLING", "ROLE_OPERATOR", 2),
                        org.assertj.core.groups.Tuple.tuple("MILLING", "WAITING_FOR_APPROVAL", "ROLE_OPERATOR", 3),
                        org.assertj.core.groups.Tuple.tuple("WAITING_FOR_APPROVAL", "ORDER_CLOSED", "ROLE_DISPATCHER", 4)
                );
        assertThat(steps.get(2).isMaterialReportRequired()).isTrue();
        assertThat(steps.get(3).isMaterialReportRequired()).isFalse();
    }

    @Test
    void rejectsSystemStatusInIntermediateStages() {
        var request = new WorkTypeWorkflowCreateRequest(
                "INVALID",
                "Некорректный",
                null,
                List.of(new WorkflowTemplateStageRequest(
                        "todo", "Новая задача", null, null,
                        "ROLE_DISPATCHER", false, false))
        );

        assertThatThrownBy(() -> service.createWorkTypeWithWorkflow(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("добавляется backend автоматически");
    }

    private OrderStatus status(String code, boolean initial, boolean terminal, boolean review) {
        OrderStatus status = new OrderStatus();
        status.setId(UUID.randomUUID());
        status.setCode(code);
        status.setName(code);
        status.setInitial(initial);
        status.setTerminal(terminal);
        status.setReview(review);
        return status;
    }

    private Role role(String code) {
        Role role = new Role();
        role.setCode(code);
        return role;
    }
}

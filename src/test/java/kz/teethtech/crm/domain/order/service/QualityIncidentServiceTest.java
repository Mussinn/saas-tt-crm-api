package kz.teethtech.crm.domain.order.service;

import kz.teethtech.crm.domain.dictionary.entity.WorkType;
import kz.teethtech.crm.domain.identity.entity.Role;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.identity.repository.UserRepository;
import kz.teethtech.crm.domain.notification.service.NotificationService;
import kz.teethtech.crm.domain.order.dto.OrderTaskStatusChangedEvent;
import kz.teethtech.crm.domain.order.dto.ReworkOptionDto;
import kz.teethtech.crm.domain.order.dto.ReworkStockWriteOffDto;
import kz.teethtech.crm.domain.order.dto.ReturnTaskForReworkRequestDto;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.repository.OrderTaskRepository;
import kz.teethtech.crm.domain.order.repository.QualityIncidentRepository;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.domain.workflow.entity.WorkflowStep;
import kz.teethtech.crm.domain.workflow.repository.OrderStatusRepository;
import kz.teethtech.crm.domain.workflow.repository.WorkflowStepRepository;
import kz.teethtech.crm.domain.warehouse.service.StockService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.CacheManager;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QualityIncidentServiceTest {

    @Mock QualityIncidentRepository incidents;
    @Mock OrderTaskRepository tasks;
    @Mock UserRepository users;
    @Mock NotificationService notifications;
    @Mock OrderStatusRepository statuses;
    @Mock WorkflowStepRepository workflowSteps;
    @Mock ApplicationEventPublisher eventPublisher;
    @Mock CacheManager cacheManager;
    @Mock StockService stockService;

    @InjectMocks QualityIncidentService service;

    @Test
    void returnForReworkMovesTaskBackAndPublishesHistoryEvent() {
        UUID taskId = UUID.randomUUID();
        UUID reporterId = UUID.randomUUID();
        UUID plastererId = UUID.randomUUID();

        OrderStatus plastering = status("PLASTERING", 2);
        OrderStatus scanning = status("SCANNING", 3);
        WorkType workType = new WorkType();
        workType.setId(UUID.randomUUID());
        workType.setCode("PHYSICAL");

        OrderTask task = new OrderTask();
        task.setId(taskId);
        task.setWorkType(workType);
        task.setStatus(scanning);

        User reporter = new User();
        reporter.setId(reporterId);
        User plasterer = new User();
        plasterer.setId(plastererId);
        plasterer.setName("Гипсовщик");
        Role role = new Role();
        role.setCode("ROLE_PLASTERER");
        plasterer.setRoles(Set.of(role));

        WorkflowStep step = new WorkflowStep();
        step.setFromStatus(plastering);
        step.setToStatus(scanning);
        step.setRequiredRole("ROLE_PLASTERER");
        step.setSortOrder(2);

        when(tasks.findByIdWithWorkflowRelations(taskId)).thenReturn(Optional.of(task));
        when(users.findByIdAndDeletedAtIsNull(reporterId)).thenReturn(Optional.of(reporter));
        when(users.findByIdAndDeletedAtIsNull(plastererId)).thenReturn(Optional.of(plasterer));
        when(statuses.findById(plastering.getId())).thenReturn(Optional.of(plastering));
        when(workflowSteps.findAllByWorkTypeIdWithRelations(workType.getId())).thenReturn(List.of(step));
        UUID incidentId = UUID.randomUUID();
        when(incidents.save(any())).thenAnswer(invocation -> {
            kz.teethtech.crm.domain.order.entity.QualityIncident incident = invocation.getArgument(0);
            incident.setId(incidentId);
            return incident;
        });

        service.returnForRework(taskId, reporterId, new ReturnTaskForReworkRequestDto(
                plastering.getId(), plastererId, "REWORK", "PLASTERING_DEFECT",
                "Дефект гипсовой модели", null, null,
                List.of(new ReworkStockWriteOffDto(UUID.randomUUID(), new BigDecimal("2.5")))
        ));

        assertThat(task.getStatus()).isSameAs(plastering);
        assertThat(task.getDentalTechnician()).isSameAs(plasterer);
        verify(stockService).writeOff(any(), eq(new BigDecimal("2.5")),
                eq("QUALITY_INCIDENT_REWORK"), eq(incidentId));
        ArgumentCaptor<Object> events = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher, org.mockito.Mockito.atLeastOnce()).publishEvent(events.capture());
        assertThat(events.getAllValues()).anySatisfy(event -> {
            assertThat(event).isInstanceOf(OrderTaskStatusChangedEvent.class);
            OrderTaskStatusChangedEvent historyEvent = (OrderTaskStatusChangedEvent) event;
            assertThat(historyEvent.oldStatusCode()).isEqualTo("SCANNING");
            assertThat(historyEvent.newStatusCode()).isEqualTo("PLASTERING");
            assertThat(historyEvent.comment()).contains("Возврат на переделку");
        });
    }

    @Test
    void getReworkOptionsReturnsEarlierStagesWithEligibleEmployees() {
        UUID taskId = UUID.randomUUID();
        OrderStatus plastering = status("PLASTERING", 2);
        OrderStatus scanning = status("SCANNING", 3);
        OrderStatus modeling = status("MODELING", 4);
        WorkType workType = new WorkType();
        workType.setId(UUID.randomUUID());

        OrderTask task = new OrderTask();
        task.setId(taskId);
        task.setWorkType(workType);
        task.setStatus(modeling);

        WorkflowStep plasteringStep = step(plastering, scanning, "ROLE_PLASTERER", 2);
        WorkflowStep scanningStep = step(scanning, modeling, "ROLE_SCANNER", 3);
        User plasterer = new User();
        plasterer.setId(UUID.randomUUID());
        plasterer.setName("Гипсовщик");

        when(tasks.findByIdWithWorkflowRelations(taskId)).thenReturn(Optional.of(task));
        when(workflowSteps.findAllByWorkTypeIdWithRelations(workType.getId()))
                .thenReturn(List.of(plasteringStep, scanningStep));
        when(users.findUsersWithActiveTaskCountByRole("ROLE_PLASTERER"))
                .thenReturn(List.<Object[]>of(new Object[]{plasterer, 2L}));
        when(users.findUsersWithActiveTaskCountByRole("ROLE_SCANNER")).thenReturn(List.of());

        List<ReworkOptionDto> result = service.getReworkOptions(taskId);

        assertThat(result).extracting(ReworkOptionDto::statusCode)
                .containsExactly("PLASTERING", "SCANNING");
        assertThat(result.get(0).eligibleAssignees()).hasSize(1);
        assertThat(result.get(0).eligibleAssignees().get(0).userId()).isEqualTo(plasterer.getId());
    }

    private OrderStatus status(String code, int sortOrder) {
        OrderStatus status = new OrderStatus();
        status.setId(UUID.randomUUID());
        status.setCode(code);
        status.setName(code);
        status.setSortOrder(sortOrder);
        return status;
    }

    private WorkflowStep step(OrderStatus from, OrderStatus to, String role, int sortOrder) {
        WorkflowStep step = new WorkflowStep();
        step.setFromStatus(from);
        step.setToStatus(to);
        step.setRequiredRole(role);
        step.setSortOrder(sortOrder);
        return step;
    }
}

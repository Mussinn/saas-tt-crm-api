package kz.teethtech.crm.domain.order.service;

import kz.teethtech.crm.domain.dictionary.entity.Material;
import kz.teethtech.crm.domain.analytics.dto.DashboardEventDto;
import kz.teethtech.crm.domain.dictionary.repository.ColorRepository;
import kz.teethtech.crm.domain.dictionary.repository.MaterialRepository;
import kz.teethtech.crm.domain.dictionary.repository.WorkTypeRepository;
import kz.teethtech.crm.domain.identity.repository.UserRepository;
import kz.teethtech.crm.domain.identity.service.TaskAssignmentService;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.mapper.OrderTaskMapper;
import kz.teethtech.crm.domain.order.exception.TaskMaterialsLockedException;
import kz.teethtech.crm.domain.order.repository.*;
import kz.teethtech.crm.domain.warehouse.repository.TaskStageMaterialUsageRepository;
import kz.teethtech.crm.domain.warehouse.service.StockReserveService;
import kz.teethtech.crm.domain.warehouse.service.TaskStageMaterialUsageService;
import kz.teethtech.crm.domain.workflow.repository.OrderStatusRepository;
import kz.teethtech.crm.domain.workflow.repository.WorkflowStepRepository;
import kz.teethtech.crm.domain.workflow.service.WorkflowService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.CacheManager;
import org.springframework.context.ApplicationEventPublisher;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderTaskMaterialUpdateServiceTest {
    @Mock OrderTaskRepository tasks;
    @Mock OrderRepository orders;
    @Mock OrderStatusRepository statuses;
    @Mock WorkTypeRepository workTypes;
    @Mock MaterialRepository materials;
    @Mock ColorRepository colors;
    @Mock WorkflowStepRepository workflowSteps;
    @Mock UserRepository users;
    @Mock TaskAssignmentService taskAssignment;
    @Mock TaskStatusAssignmentService statusAssignment;
    @Mock WorkflowService workflow;
    @Mock StockReserveService reserves;
    @Mock TaskStageMaterialUsageService stageUsageService;
    @Mock TaskStageMaterialUsageRepository stageUsages;
    @Mock OrderTaskMapper mapper;
    @Mock CacheManager cache;
    @Mock ApplicationEventPublisher events;
    @InjectMocks OrderTaskService service;

    @Test
    void replacesMaterialsAndRecalculatesReserve() {
        UUID taskId = UUID.randomUUID();
        Material oldMaterial = material();
        Material newMaterial = material();
        OrderTask task = new OrderTask();
        task.setId(taskId);
        task.setMaterials(new LinkedHashSet<>(List.of(oldMaterial)));

        when(tasks.findById(taskId)).thenReturn(Optional.of(task));
        when(stageUsages.existsByOrderTask_Id(taskId)).thenReturn(false);
        when(materials.findAllByIdInAndIsActiveTrueAndDeletedAtIsNull(Set.of(newMaterial.getId())))
                .thenReturn(List.of(newMaterial));

        service.updateMaterials(taskId, List.of(newMaterial.getId()));

        verify(reserves).replaceReserveForTask(task);
        verify(events).publishEvent(any(DashboardEventDto.class));
    }

    @Test
    void rejectsChangesAfterStageAccountingStarted() {
        UUID taskId = UUID.randomUUID();
        OrderTask task = new OrderTask();
        task.setId(taskId);
        when(tasks.findById(taskId)).thenReturn(Optional.of(task));
        when(stageUsages.existsByOrderTask_Id(taskId)).thenReturn(true);

        assertThatThrownBy(() -> service.updateMaterials(taskId, List.of(UUID.randomUUID())))
                .isInstanceOf(TaskMaterialsLockedException.class)
                .hasMessageContaining("поэтапного учёта");

        verifyNoInteractions(materials, reserves);
    }

    private Material material() {
        Material material = new Material();
        material.setId(UUID.randomUUID());
        material.setName("Материал");
        material.setActive(true);
        return material;
    }
}

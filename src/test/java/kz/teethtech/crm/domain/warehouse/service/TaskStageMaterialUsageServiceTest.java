package kz.teethtech.crm.domain.warehouse.service;

import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.warehouse.dto.StageMaterialUsageRequest;
import kz.teethtech.crm.domain.warehouse.entity.Nomenclature;
import kz.teethtech.crm.domain.warehouse.entity.StockReserve;
import kz.teethtech.crm.domain.warehouse.entity.TaskStageMaterialUsage;
import kz.teethtech.crm.domain.warehouse.exception.MaterialUsageException;
import kz.teethtech.crm.domain.warehouse.repository.NomenclatureRepository;
import kz.teethtech.crm.domain.warehouse.repository.StockReserveRepository;
import kz.teethtech.crm.domain.warehouse.repository.TaskStageMaterialUsageRepository;
import kz.teethtech.crm.domain.warehouse.repository.TaskMaterialPlanRepository;
import kz.teethtech.crm.domain.warehouse.repository.StockMovementRepository;
import kz.teethtech.crm.domain.order.repository.OrderTaskRepository;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.domain.workflow.entity.WorkflowStep;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskStageMaterialUsageServiceTest {
    @Mock TaskStageMaterialUsageRepository usages;
    @Mock StockReserveRepository reserves;
    @Mock NomenclatureRepository nomenclatures;
    @Mock StockService stockService;
    @Mock WarehouseLockStatusService warehouseLockStatusService;
    @Mock TaskMaterialPlanRepository plans;
    @Mock StockMovementRepository movements;
    @Mock OrderTaskRepository tasks;
    @InjectMocks TaskStageMaterialUsageService service;

    @Test
    void requiresReportWhenWorkflowStepDemandsIt() {
        WorkflowStep step = step(true, false);
        assertThatThrownBy(() -> service.recordForTransition(
                task(), step, actor(), UUID.randomUUID(), List.of()))
                .isInstanceOf(MaterialUsageException.class)
                .hasMessageContaining("обязателен");
    }

    @Test
    void rejectsBrokenMaterialConservation() {
        var input = new StageMaterialUsageRequest(UUID.randomUUID(), bd("10"), bd("7"), bd("1"), bd("1"), null);
        assertThatThrownBy(() -> service.recordForTransition(
                task(), step(false, true), actor(), UUID.randomUUID(), List.of(input)))
                .isInstanceOf(MaterialUsageException.class)
                .hasMessageContaining("Выданное количество");
    }

    @Test
    void recordsDraftConsumptionWithoutChangingPhysicalStockOrReserve() {
        OrderTask task = task();
        WorkflowStep step = step(true, false);
        User actor = actor();
        UUID nomenclatureId = UUID.randomUUID();
        var input = new StageMaterialUsageRequest(
                nomenclatureId, bd("10"), bd("7"), bd("2"), bd("1"), "этап керамики");
        Nomenclature nomenclature = new Nomenclature();
        nomenclature.setId(nomenclatureId);
        nomenclature.setName("Керамика");
        nomenclature.setActive(true);
        StockReserve reserve = new StockReserve();
        reserve.setId(UUID.randomUUID());
        reserve.setOrderTaskId(task.getId());
        reserve.setNomenclatureId(nomenclatureId);
        reserve.setStandardQuantity(bd("10"));
        reserve.setWasteQuantity(bd("2"));
        reserve.setReservedQuantity(bd("12"));

        when(nomenclatures.findById(nomenclatureId)).thenReturn(Optional.of(nomenclature));
        when(reserves.findByOrderTaskIdAndNomenclatureId(task.getId(), nomenclatureId))
                .thenReturn(Optional.of(reserve));
        when(stockService.lockAndGetCurrentBalance(nomenclatureId)).thenReturn(bd("100"));
        when(reserves.getTotalReservedQuantity(nomenclatureId)).thenReturn(bd("12"));
        when(usages.findFirstByReportId(any())).thenReturn(Optional.empty());
        when(usages.save(any())).thenAnswer(invocation -> {
            TaskStageMaterialUsage usage = invocation.getArgument(0);
            usage.setId(UUID.randomUUID());
            return usage;
        });

        service.recordForTransition(task, step, actor, UUID.randomUUID(), List.of(input));

        verify(stockService, never()).writeOffWithNormBreakdown(any(), any(), any(), any(), any(), any());
        verify(reserves, never()).delete(reserve);
        org.assertj.core.api.Assertions.assertThat(reserve.getReservedQuantity()).isEqualByComparingTo("12");
    }

    @Test
    void finalizesAccumulatedFactWithSinglePhysicalWriteOff() {
        OrderTask task = task();
        UUID nomenclatureId = UUID.randomUUID();
        Nomenclature nomenclature = new Nomenclature();
        nomenclature.setId(nomenclatureId);
        TaskStageMaterialUsage usage = new TaskStageMaterialUsage();
        usage.setId(UUID.randomUUID());
        usage.setOrderTask(task);
        usage.setNomenclature(nomenclature);
        usage.setIssuedQuantity(bd("10"));
        usage.setConsumedQuantity(bd("7"));
        usage.setWasteQuantity(bd("2"));
        usage.setReturnedQuantity(bd("1"));
        when(usages.findByOrderTask_IdOrderByCreatedAtAsc(task.getId())).thenReturn(List.of(usage));
        when(movements.sumHistoricalStageWriteOff(nomenclatureId, List.of(usage.getId())))
                .thenReturn(BigDecimal.ZERO);

        service.finalizeTask(task);

        verify(stockService).writeOffWithNormBreakdown(nomenclatureId, bd("9"), bd("7"), bd("2"),
                "TASK_MATERIAL_FINALIZED", task.getId());
        verify(reserves).deleteByOrderTaskId(task.getId());
        org.assertj.core.api.Assertions.assertThat(task.getMaterialsFinalizedAt()).isNotNull();
    }

    private WorkflowStep step(boolean required, boolean allowUnplanned) {
        OrderStatus from = new OrderStatus(); from.setId(UUID.randomUUID()); from.setCode("CERAMICS");
        OrderStatus to = new OrderStatus(); to.setId(UUID.randomUUID()); to.setCode("QC");
        WorkflowStep step = new WorkflowStep();
        step.setId(UUID.randomUUID()); step.setFromStatus(from); step.setToStatus(to);
        step.setMaterialReportRequired(required); step.setAllowUnplannedMaterials(allowUnplanned);
        return step;
    }

    private OrderTask task() { OrderTask task = new OrderTask(); task.setId(UUID.randomUUID()); return task; }
    private User actor() { User user = new User(); user.setId(UUID.randomUUID()); return user; }
    private BigDecimal bd(String value) { return new BigDecimal(value); }
}

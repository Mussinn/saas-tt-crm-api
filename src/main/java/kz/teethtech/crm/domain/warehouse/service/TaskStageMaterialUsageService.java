package kz.teethtech.crm.domain.warehouse.service;

import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.exception.OrderTaskNotFoundException;
import kz.teethtech.crm.domain.order.repository.OrderTaskRepository;
import kz.teethtech.crm.domain.warehouse.dto.StageMaterialUsageRequest;
import kz.teethtech.crm.domain.warehouse.dto.TaskMaterialPlanItemDto;
import kz.teethtech.crm.domain.warehouse.dto.TaskMaterialAccountingDto;
import kz.teethtech.crm.domain.warehouse.dto.TaskMaterialAccountingItemDto;
import kz.teethtech.crm.domain.warehouse.dto.TaskStageMaterialUsageDto;
import kz.teethtech.crm.domain.warehouse.entity.StockReserve;
import kz.teethtech.crm.domain.warehouse.entity.TaskStageMaterialUsage;
import kz.teethtech.crm.domain.warehouse.exception.MaterialUsageException;
import kz.teethtech.crm.domain.warehouse.exception.NomenclatureNotFoundException;
import kz.teethtech.crm.domain.warehouse.repository.NomenclatureRepository;
import kz.teethtech.crm.domain.warehouse.repository.StockReserveRepository;
import kz.teethtech.crm.domain.warehouse.repository.TaskStageMaterialUsageRepository;
import kz.teethtech.crm.domain.warehouse.repository.TaskMaterialPlanRepository;
import kz.teethtech.crm.domain.warehouse.repository.StockMovementRepository;
import kz.teethtech.crm.domain.workflow.entity.WorkflowStep;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaskStageMaterialUsageService {
    private final TaskStageMaterialUsageRepository usages;
    private final StockReserveRepository reserves;
    private final NomenclatureRepository nomenclatures;
    private final StockService stockService;
    private final WarehouseLockStatusService warehouseLockStatusService;
    private final TaskMaterialPlanRepository plans;
    private final StockMovementRepository movements;
    private final OrderTaskRepository tasks;

    @Transactional
    public void recordForTransition(OrderTask task, WorkflowStep step, User actor,
                                    UUID requestedReportId, List<StageMaterialUsageRequest> inputs) {
        List<StageMaterialUsageRequest> safeInputs = inputs == null ? List.of() : inputs;
        if (task.getMaterialsFinalizedAt() != null) {
            if (!safeInputs.isEmpty()) {
                throw new MaterialUsageException("Материальные расходы задачи уже окончательно зафиксированы");
            }
            return;
        }
        if (step.isMaterialReportRequired() && safeInputs.isEmpty()) {
            throw new MaterialUsageException("Для перехода на следующий этап обязателен отчёт по материалам");
        }
        if (safeInputs.isEmpty()) return;

        warehouseLockStatusService.lockAndAssertUnlocked();
        UUID reportId = requestedReportId != null ? requestedReportId : UUID.randomUUID();
        var existing = usages.findFirstByReportId(reportId);
        if (existing.isPresent()) {
            TaskStageMaterialUsage saved = existing.get();
            if (!saved.getOrderTask().getId().equals(task.getId())
                    || !saved.getWorkflowStep().getId().equals(step.getId())) {
                throw new MaterialUsageException("materialReportId уже использован для другой операции");
            }
            return;
        }

        Set<UUID> uniqueNomenclatures = new HashSet<>();
        for (StageMaterialUsageRequest input : safeInputs) {
            if (!uniqueNomenclatures.add(input.nomenclatureId())) {
                throw new MaterialUsageException("Одна номенклатура не должна повторяться в отчёте этапа");
            }
            validateConservation(input);
            recordItem(task, step, actor, reportId, input);
        }
    }

    private void recordItem(OrderTask task, WorkflowStep step, User actor, UUID reportId,
                            StageMaterialUsageRequest input) {
        var nomenclature = nomenclatures.findById(input.nomenclatureId())
                .filter(n -> n.isActive() && n.getDeletedAt() == null)
                .orElseThrow(() -> new NomenclatureNotFoundException(input.nomenclatureId()));
        StockReserve ownReserve = reserves
                .findByOrderTaskIdAndNomenclatureId(task.getId(), input.nomenclatureId())
                .orElse(null);
        BigDecimal netConsumption = input.consumedQuantity().add(input.wasteQuantity());
        BigDecimal previouslyDeclared = usages
                .findByOrderTask_IdAndNomenclature_Id(task.getId(), input.nomenclatureId()).stream()
                .map(u -> u.getConsumedQuantity().add(u.getWasteQuantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal cumulativeConsumption = previouslyDeclared.add(netConsumption);
        BigDecimal ownReserved = ownReserve != null ? ownReserve.getReservedQuantity() : BigDecimal.ZERO;

        if (ownReserve == null && !step.isAllowUnplannedMaterials()) {
            throw new MaterialUsageException("Материал " + nomenclature.getName()
                    + " отсутствует в рецепте задачи, а внеплановый расход запрещён");
        }

        BigDecimal physical = stockService.lockAndGetCurrentBalance(input.nomenclatureId());
        BigDecimal allReserved = reserves.getTotalReservedQuantity(input.nomenclatureId());
        BigDecimal unreserved = physical.subtract(allReserved).max(BigDecimal.ZERO);
        BigDecimal permitted = ownReserved.add(unreserved);
        if (cumulativeConsumption.compareTo(permitted) > 0) {
            throw new MaterialUsageException("Недостаточно материала с учётом резервов других заказов. Доступно: "
                    + permitted + ", накопительный факт: " + cumulativeConsumption);
        }
        if (cumulativeConsumption.compareTo(ownReserved) > 0 && !step.isAllowUnplannedMaterials()) {
            throw new MaterialUsageException("Фактический расход превышает резерв задачи. Перерасход запрещён настройкой этапа");
        }

        TaskStageMaterialUsage usage = new TaskStageMaterialUsage();
        usage.setReportId(reportId);
        usage.setOrderTask(task);
        usage.setWorkflowStep(step);
        usage.setFromStatus(step.getFromStatus());
        usage.setToStatus(step.getToStatus());
        usage.setNomenclature(nomenclature);
        usage.setActorId(actor.getId());
        usage.setIssuedQuantity(input.issuedQuantity());
        usage.setConsumedQuantity(input.consumedQuantity());
        usage.setWasteQuantity(input.wasteQuantity());
        usage.setReturnedQuantity(input.returnedQuantity());
        usage.setNote(input.note());
        usages.save(usage);

        // This is a draft declaration only. Physical stock and historical cost
        // are changed atomically by finalizeTask() on the terminal transition.
    }

    @Transactional
    public void finalizeTask(OrderTask task) {
        if (task.getMaterialsFinalizedAt() != null) return;
        warehouseLockStatusService.lockAndAssertUnlocked();

        List<TaskStageMaterialUsage> taskUsages = usages.findByOrderTask_IdOrderByCreatedAtAsc(task.getId());
        Map<UUID, MaterialTotals> totals = aggregate(taskUsages);

        // Backward compatibility: a task with no stage declarations consumes
        // its immutable plan when it is completed.
        if (totals.isEmpty()) {
            plans.findByOrderTask_IdOrderByNomenclature_NameAsc(task.getId()).forEach(plan ->
                    totals.put(plan.getNomenclature().getId(), new MaterialTotals(
                            BigDecimal.ZERO, plan.getStandardQuantity(), plan.getWasteQuantity(), BigDecimal.ZERO)));
        }

        for (var entry : totals.entrySet()) {
            UUID nomenclatureId = entry.getKey();
            MaterialTotals total = entry.getValue();
            BigDecimal declared = total.consumed().add(total.waste());
            List<UUID> usageIds = taskUsages.stream()
                    .filter(u -> u.getNomenclature().getId().equals(nomenclatureId))
                    .map(TaskStageMaterialUsage::getId).toList();
            BigDecimal alreadyWritten = usageIds.isEmpty() ? BigDecimal.ZERO
                    : movements.sumHistoricalStageWriteOff(nomenclatureId, usageIds);
            BigDecimal remainingWriteOff = declared.subtract(alreadyWritten);
            if (remainingWriteOff.signum() < 0) {
                throw new MaterialUsageException("Историческое списание превышает зафиксированный факт задачи");
            }
            if (remainingWriteOff.signum() > 0) {
                BigDecimal remainingConsumed = total.consumed().subtract(alreadyWritten).max(BigDecimal.ZERO);
                BigDecimal remainingWaste = remainingWriteOff.subtract(remainingConsumed);
                stockService.writeOffWithNormBreakdown(nomenclatureId, remainingWriteOff,
                        remainingConsumed, remainingWaste, "TASK_MATERIAL_FINALIZED", task.getId());
            }
        }

        reserves.deleteByOrderTaskId(task.getId());
        task.setMaterialsFinalizedAt(OffsetDateTime.now());
    }

    private void validateConservation(StageMaterialUsageRequest input) {
        BigDecimal distributed = input.consumedQuantity()
                .add(input.wasteQuantity())
                .add(input.returnedQuantity());
        if (input.issuedQuantity().compareTo(distributed) != 0) {
            throw new MaterialUsageException("Выданное количество должно равняться использованному + потерям + возврату");
        }
    }

    @Transactional(readOnly = true)
    public List<TaskMaterialPlanItemDto> getMaterialPlan(UUID taskId) {
        return plans.findByOrderTask_IdOrderByNomenclature_NameAsc(taskId).stream().map(plan -> {
            var n = plan.getNomenclature();
            return new TaskMaterialPlanItemDto(
                    n.getId(), n.getName(), n.getUnit(),
                    plan.getStandardQuantity(), plan.getWasteQuantity(), plan.getPlannedQuantity());
        }).toList();
    }

    @Transactional(readOnly = true)
    public TaskMaterialAccountingDto getAccounting(UUID taskId) {
        OrderTask task = tasks.findById(taskId).filter(t -> t.getDeletedAt() == null)
                .orElseThrow(() -> new OrderTaskNotFoundException(taskId));
        List<TaskStageMaterialUsage> taskUsages = usages.findByOrderTask_IdOrderByCreatedAtAsc(task.getId());
        Map<UUID, MaterialTotals> actual = aggregate(taskUsages);
        Map<UUID, kz.teethtech.crm.domain.warehouse.entity.TaskMaterialPlan> planByNomenclature = new LinkedHashMap<>();
        plans.findByOrderTask_IdOrderByNomenclature_NameAsc(task.getId())
                .forEach(p -> planByNomenclature.put(p.getNomenclature().getId(), p));
        Set<UUID> ids = new java.util.LinkedHashSet<>(planByNomenclature.keySet());
        ids.addAll(actual.keySet());
        List<TaskMaterialAccountingItemDto> items = new ArrayList<>();
        for (UUID id : ids) {
            var plan = planByNomenclature.get(id);
            MaterialTotals total = actual.getOrDefault(id, MaterialTotals.ZERO);
            var nomenclature = plan != null ? plan.getNomenclature() : nomenclatures.findById(id)
                    .orElseThrow(() -> new NomenclatureNotFoundException(id));
            BigDecimal plannedStandard = plan != null ? plan.getStandardQuantity() : BigDecimal.ZERO;
            BigDecimal plannedWaste = plan != null ? plan.getWasteQuantity() : BigDecimal.ZERO;
            BigDecimal plannedTotal = plan != null ? plan.getPlannedQuantity() : BigDecimal.ZERO;
            BigDecimal fact = total.consumed().add(total.waste());
            List<UUID> usageIds = taskUsages.stream().filter(u -> u.getNomenclature().getId().equals(id))
                    .map(TaskStageMaterialUsage::getId).toList();
            List<UUID> safeUsageIds = usageIds.isEmpty() ? List.of(task.getId()) : usageIds;
            BigDecimal cost = task.getMaterialsFinalizedAt() == null ? BigDecimal.ZERO
                    : movements.sumFinalizedTaskMaterialCost(task.getId(), id, safeUsageIds);
            items.add(new TaskMaterialAccountingItemDto(id, nomenclature.getName(), nomenclature.getUnit(),
                    plannedStandard, plannedWaste, plannedTotal, total.issued(), total.consumed(), total.waste(),
                    total.returned(), fact, fact.subtract(plannedTotal), cost));
        }
        return new TaskMaterialAccountingDto(task.getId(), task.getMaterialsFinalizedAt() != null,
                task.getMaterialsFinalizedAt(), items);
    }

    private Map<UUID, MaterialTotals> aggregate(List<TaskStageMaterialUsage> source) {
        Map<UUID, MaterialTotals> result = new LinkedHashMap<>();
        for (TaskStageMaterialUsage usage : source) {
            UUID id = usage.getNomenclature().getId();
            result.merge(id, new MaterialTotals(usage.getIssuedQuantity(), usage.getConsumedQuantity(),
                    usage.getWasteQuantity(), usage.getReturnedQuantity()), MaterialTotals::add);
        }
        return result;
    }

    private record MaterialTotals(BigDecimal issued, BigDecimal consumed, BigDecimal waste, BigDecimal returned) {
        private static final MaterialTotals ZERO = new MaterialTotals(
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        private MaterialTotals add(MaterialTotals other) {
            return new MaterialTotals(issued.add(other.issued), consumed.add(other.consumed),
                    waste.add(other.waste), returned.add(other.returned));
        }
    }

    @Transactional(readOnly = true)
    public List<TaskStageMaterialUsageDto> getHistory(UUID taskId) {
        return usages.findByOrderTask_IdOrderByCreatedAtAsc(taskId).stream()
                .map(u -> new TaskStageMaterialUsageDto(
                        u.getId(), u.getReportId(), u.getWorkflowStep().getId(),
                        u.getFromStatus().getCode(), u.getToStatus().getCode(),
                        u.getNomenclature().getId(), u.getNomenclature().getName(), u.getActorId(),
                        u.getIssuedQuantity(), u.getConsumedQuantity(), u.getWasteQuantity(),
                        u.getReturnedQuantity(), u.getNote(), u.getCreatedAt()))
                .toList();
    }
}

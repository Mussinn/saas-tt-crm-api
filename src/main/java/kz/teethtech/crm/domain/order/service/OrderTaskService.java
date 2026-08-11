package kz.teethtech.crm.domain.order.service;

import kz.teethtech.crm.domain.dictionary.entity.Color;
import kz.teethtech.crm.domain.analytics.dto.DashboardEventDto;
import kz.teethtech.crm.domain.dictionary.entity.Material;
import kz.teethtech.crm.domain.dictionary.entity.WorkType;
import kz.teethtech.crm.domain.dictionary.exception.DictionaryEntityNotFoundException;
import kz.teethtech.crm.domain.dictionary.repository.ColorRepository;
import kz.teethtech.crm.domain.dictionary.repository.MaterialRepository;
import kz.teethtech.crm.domain.dictionary.repository.WorkTypeRepository;
import kz.teethtech.crm.domain.identity.entity.Role;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.identity.exception.UserNotFoundException;
import kz.teethtech.crm.domain.identity.repository.UserRepository;
import kz.teethtech.crm.domain.identity.service.TaskAssignmentService;
import kz.teethtech.crm.domain.order.dto.*;
import kz.teethtech.crm.domain.order.entity.Order;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.enums.AssignmentMode;
import kz.teethtech.crm.domain.order.exception.OrderNotFoundException;
import kz.teethtech.crm.domain.order.exception.OrderTaskNotFoundException;
import kz.teethtech.crm.domain.order.exception.TaskMaterialsLockedException;
import kz.teethtech.crm.domain.order.mapper.OrderTaskMapper;
import kz.teethtech.crm.domain.order.repository.*;
import kz.teethtech.crm.domain.warehouse.service.StockReserveService;
import kz.teethtech.crm.domain.warehouse.service.TaskStageMaterialUsageService;
import kz.teethtech.crm.domain.warehouse.repository.TaskStageMaterialUsageRepository;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.domain.workflow.entity.WorkflowStep;
import kz.teethtech.crm.domain.workflow.exception.InvalidStatusTransitionException;
import kz.teethtech.crm.domain.workflow.exception.OrderStatusNotFoundException;
import kz.teethtech.crm.domain.workflow.repository.OrderStatusRepository;
import kz.teethtech.crm.domain.workflow.repository.WorkflowStepRepository;
import kz.teethtech.crm.domain.workflow.service.WorkflowService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.CacheManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderTaskService {

    private final OrderTaskRepository orderTaskRepository;
    private final OrderRepository orderRepository;
    private final OrderStatusRepository orderStatusRepository;
    private final WorkTypeRepository workTypeRepository;
    private final MaterialRepository materialRepository;
    private final ColorRepository colorRepository;
    private final WorkflowStepRepository workflowStepRepository;
    private final UserRepository userRepository;

    private final TaskAssignmentService taskAssignmentService;
    private final TaskStatusAssignmentService taskStatusAssignmentService;
    private final WorkflowService workflowService;
    private final StockReserveService stockReserveService;
    private final TaskStageMaterialUsageService stageMaterialUsageService;
    private final TaskStageMaterialUsageRepository stageMaterialUsages;

    private final OrderTaskMapper orderTaskMapper;

    private final CacheManager cacheManager;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public EmployeeCalendarDto getEmployeeCalendar(UUID employeeId, int year, int month) {
        YearMonth requestedMonth = YearMonth.of(year, month);
        List<EmployeeCalendarTaskDto> tasks = orderTaskRepository.findEmployeeCalendarTasks(
                employeeId,
                requestedMonth.atDay(1),
                requestedMonth.plusMonths(1).atDay(1)
        );

        Map<java.time.LocalDate, List<EmployeeCalendarTaskDto>> tasksByDate = tasks.stream()
                .collect(Collectors.groupingBy(
                        EmployeeCalendarTaskDto::deadline,
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        List<EmployeeCalendarDayDto> days = tasksByDate.entrySet().stream()
                .map(entry -> new EmployeeCalendarDayDto(
                        entry.getKey(),
                        entry.getValue().size(),
                        List.copyOf(entry.getValue())
                ))
                .toList();

        return new EmployeeCalendarDto(year, month, days);
    }

    @Transactional
    public UUID create(OrderTaskCreateRequestDto taskDto) {
        OrderTask task = new OrderTask();
        WorkType workType = workTypeRepository.findById(taskDto.workTypeId())
                .orElseThrow(() -> new DictionaryEntityNotFoundException("Вид работы", taskDto.workTypeId()));
        Set<Material> materials = resolveMaterials(taskDto.materialIds());
        Color color = colorRepository.findById(taskDto.colorId())
                .orElseThrow(() -> new DictionaryEntityNotFoundException("Цвет", taskDto.colorId()));
        Order order = orderRepository.findById(taskDto.orderId())
                .orElseThrow(() -> new OrderNotFoundException(taskDto.orderId()));

        task.setOrder(order);
        task.setWorkType(workType);
        task.setMaterials(materials);
        task.setColor(color);
        List<OrderStatus> initialStatuses = workflowStepRepository.findInitialStatuses(workType.getId());
        if (initialStatuses.size() != 1) {
            throw new IllegalStateException("Для вида работы должен быть ровно один начальный статус");
        }
        task.setStatus(initialStatuses.get(0));
        task.setQuantity(taskDto.quantity());
        task.setPricePerUnit(taskDto.pricePerUnit());
        task.setDiscountPercent(taskDto.discountPercent());
        task.setToothNumbers(taskDto.toothNumbers() != null ? new ArrayList<>(taskDto.toothNumbers()) : null);

        AssignmentMode mode = taskDto.assignmentMode() != null
                ? taskDto.assignmentMode()
                : AssignmentMode.AUTO;
        taskStatusAssignmentService.applyAssignmentPlan(task, mode, taskDto.statusAssignees());

        OrderTask saved = orderTaskRepository.save(task);

        stockReserveService.reserveForTask(saved);

        eventPublisher.publishEvent(new DashboardEventDto("TASK_CREATED", saved.getId(), saved.getStatus().getCode()));
        return saved.getId();
    }

    @Transactional
    public void update(UUID id, OrderTaskUpdateRequestDto requestDto) {
        OrderTask orderTask = orderTaskRepository.findById(id)
                .orElseThrow(() -> new OrderTaskNotFoundException(id));

        Set<UUID> oldMaterialIds = materialIdSet(orderTask);
        Integer oldQuantity = orderTask.getQuantity();
        UUID oldWorkTypeId = orderTask.getWorkType() != null ? orderTask.getWorkType().getId() : null;

        orderTaskMapper.updateEntityFromDto(requestDto, orderTask);

        if (requestDto.workTypeId() != null) {
            WorkType workType = workTypeRepository.findById(requestDto.workTypeId())
                    .orElseThrow(() -> new DictionaryEntityNotFoundException("Тип работы", requestDto.workTypeId()));
            orderTask.setWorkType(workType);
        }

        if (requestDto.colorId() != null) {
            Color color = colorRepository.findById(requestDto.colorId())
                    .orElseThrow(() -> new DictionaryEntityNotFoundException("Цвет", requestDto.colorId()));
            orderTask.setColor(color);
        }

        if (requestDto.materialIds() != null) {
            orderTask.setMaterials(resolveMaterials(requestDto.materialIds()));
        }

        if (requestDto.toothNumbers() != null) {
            orderTask.updateTeeth(requestDto.toothNumbers());
        }

        boolean workTypeChanged = requestDto.workTypeId() != null
                && !Objects.equals(oldWorkTypeId, requestDto.workTypeId());
        boolean assignmentUpdateRequested =
                requestDto.assignmentMode() != null || requestDto.statusAssignees() != null;

        if (assignmentUpdateRequested) {
            AssignmentMode mode = requestDto.assignmentMode() != null
                    ? requestDto.assignmentMode()
                    : orderTask.getAssignmentMode();
            taskStatusAssignmentService.replaceAssignmentPlan(
                    orderTask,
                    mode,
                    requestDto.statusAssignees()
            );
        } else if (workTypeChanged) {
            // старый план статусов больше не валиден для нового workType
            taskStatusAssignmentService.replaceAssignmentPlan(orderTask, AssignmentMode.AUTO, null);
        }

        Integer newQuantity = requestDto.quantity() != null ? requestDto.quantity() : oldQuantity;

        boolean materialChanged = !oldMaterialIds.equals(materialIdSet(orderTask));
        boolean quantityChanged = !Objects.equals(oldQuantity, newQuantity);

        if (materialChanged || quantityChanged || workTypeChanged) {
            if (stageMaterialUsages.existsByOrderTask_Id(orderTask.getId())) {
                throw new IllegalStateException("Нельзя менять вид работы, материал или количество после начала поэтапного учёта расхода");
            }
            stockReserveService.replaceReserveForTask(orderTask);
        }

        eventPublisher.publishEvent(new DashboardEventDto(
                "TASK_UPDATED", orderTask.getId(),
                orderTask.getStatus() != null ? orderTask.getStatus().getCode() : null));
    }

    @Transactional
    public void updateMaterials(UUID taskId, List<UUID> materialIds) {
        OrderTask task = orderTaskRepository.findById(taskId)
                .orElseThrow(() -> new OrderTaskNotFoundException(taskId));

        if (stageMaterialUsages.existsByOrderTask_Id(taskId)) {
            throw new TaskMaterialsLockedException();
        }

        Set<UUID> oldMaterialIds = materialIdSet(task);
        task.setMaterials(resolveMaterials(materialIds));

        if (!oldMaterialIds.equals(materialIdSet(task))) {
            stockReserveService.replaceReserveForTask(task);
            eventPublisher.publishEvent(new DashboardEventDto(
                    "TASK_UPDATED",
                    task.getId(),
                    task.getStatus() != null ? task.getStatus().getCode() : null
            ));
        }
    }

    @Transactional
    public void deleteById(UUID id) {
        OrderTask orderTask = orderTaskRepository.findById(id)
                .orElseThrow(() -> new OrderTaskNotFoundException(id));

        if (stageMaterialUsages.existsByOrderTask_Id(id)) {
            throw new IllegalStateException("Нельзя удалить задачу после фактического списания материалов");
        }
        stockReserveService.releaseReserveForTask(id);
        orderTaskRepository.delete(orderTask);

        eventPublisher.publishEvent(new DashboardEventDto(
                "TASK_DELETED", orderTask.getId(),
                orderTask.getStatus() != null ? orderTask.getStatus().getCode() : null));
    }

    @Transactional
    public void updateTaskStatus(UUID taskId, UpdateTaskStatusRequest request, UUID userId) {
        User user = userRepository.findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        updateTaskStatus(taskId, request, user);
    }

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

        WorkflowStep transition = workflowStepRepository
                .findByWorkType_CodeAndFromStatus_IdAndToStatus_Id(workTypeCode, oldStatus.getId(), nextStatus.getId())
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

        if (cacheManager.getCache("analyticsCache") != null) {
            cacheManager.getCache("analyticsCache").evict("dashboard");
        }
    }

    @Transactional(readOnly = true)
    public List<KanbanColumnDto> getOrderKanbanBoard(UUID orderId, UUID userId) {
        User user = findActiveUser(userId);

        List<OrderTask> tasks = orderTaskRepository.findByOrderIdWithRelations(orderId);
        if (tasks.isEmpty()) {
            return List.of();
        }

        Set<String> workTypeCodes = tasks.stream()
                .map(t -> t.getWorkType().getCode())
                .collect(Collectors.toSet());

        List<OrderStatus> activeStatusesForBoard = workflowStepRepository.findDistinctStatusesByWorkTypeCodes(workTypeCodes);
        List<WorkflowStep> allSteps = workflowStepRepository.findAll();
        Set<String> userRoleCodes = user.getRoles().stream().map(Role::getCode).collect(Collectors.toSet());

        List<OrderTaskDto> mappedTasks = tasks.stream()
                .map(task -> {
                    List<UUID> allowedNextStatuses = allSteps.stream()
                            .filter(step -> step.getWorkType().getCode().equals(task.getWorkType().getCode()))
                            .filter(step -> step.getFromStatus().getId().equals(task.getStatus().getId()))
                            .filter(step -> userRoleCodes.contains(step.getRequiredRole()))
                            .map(step -> step.getToStatus().getId())
                            .toList();

                    return new OrderTaskDto(
                            task.getId(), task.getOrder().getId(), task.getWorkType().getName(),
                            task.getWorkType().getCode(), materialIds(task), materialNames(task),
                            task.getColor().getCode(), task.getQuantity(), task.getTotalTask(),
                            task.getStatus().getName(), task.getStatus().getCode(),
                            task.getDentalTechnician() != null ? task.getDentalTechnician().getName() : "Не назначен",
                            new ArrayList<>(task.getToothNumbers()), allowedNextStatuses);
                })
                .toList();

        Map<String, List<OrderTaskDto>> groupedTasks = mappedTasks.stream()
                .collect(Collectors.groupingBy(OrderTaskDto::currentStatusCode));

        return activeStatusesForBoard.stream()
                .map(status -> {
                    List<OrderTaskDto> tasksDto = groupedTasks.getOrDefault(status.getCode(), List.of());
                    return new KanbanColumnDto(status.getCode(), status.getName(), tasksDto.size(), tasksDto);
                })
                .toList();
    }

    @Transactional
    public void assignTechnician(UUID taskId, UUID userId) {
        OrderTask task = orderTaskRepository.findById(taskId)
                .orElseThrow(() -> new OrderTaskNotFoundException(taskId));

        User technician = findActiveUser(userId);

        task.setDentalTechnician(technician);
        orderTaskRepository.save(task);
        eventPublisher.publishEvent(new DashboardEventDto(
                "TASK_ASSIGNED", task.getId(),
                task.getStatus() != null ? task.getStatus().getCode() : null));
    }

    @Transactional(readOnly = true)
    public EmployeeKanbanBoardDto getEmployeeKanbanBoard(UUID orderId, UUID userId) {
        User user = findActiveUser(userId);

        List<OrderTask> tasks = orderTaskRepository.findByOrderIdWithRelations(orderId);
        return buildEmployeeBoard(tasks, user);
    }

    @Transactional(readOnly = true)
    public EmployeeKanbanBoardDto getEmployeeKanbanBoard(UUID userId) {
        User user = findActiveUser(userId);

        List<OrderTask> tasks = orderTaskRepository.findAllActiveWithRelations();
        return buildEmployeeBoard(tasks, user);
    }

    @Transactional(readOnly = true)
    public List<UserAssignmentDto> getEligibleAssignees(UUID taskId, UUID nextStatusId) {
        OrderTask task = orderTaskRepository.findByIdWithWorkflowRelations(taskId)
                .orElseThrow(() -> new OrderTaskNotFoundException(taskId));

        String requiredRole = workflowService.getRequiredRoleForTransition(
                task.getWorkType().getCode(),
                task.getStatus().getId(),
                nextStatusId
        );

        if (requiredRole == null) {
            throw new InvalidStatusTransitionException("Для данного перехода не определена роль");
        }

        UUID currentTechnicianId = (task.getDentalTechnician() != null)
                ? task.getDentalTechnician().getId()
                : null;

        List<Object[]> results = userRepository.findUsersWithActiveTaskCountByRole(requiredRole);

        return results.stream()
                .map(obj -> {
                    User user = (User) obj[0];
                    Long count = (Long) obj[1];
                    boolean isCurrent = user.getId().equals(currentTechnicianId);

                    return new UserAssignmentDto(user.getId(), user.getName(), count, isCurrent);
                })
                .sorted(Comparator.comparing((UserAssignmentDto dto) -> !dto.isCurrent())
                        .thenComparing(UserAssignmentDto::activeTaskCount))
                .collect(Collectors.toList());
    }


    @Transactional(readOnly = true)
    public List<UserAssignmentDto> getEligibleAssigneesForTask(UUID taskId) {
        OrderTask task = orderTaskRepository.findByIdWithWorkflowRelations(taskId)
                .orElseThrow(() -> new OrderTaskNotFoundException(taskId));

        String requiredRole = workflowService
                .getRequiredRoleForStatus(task.getWorkType().getCode(), task.getStatus().getId())
                .orElse(null);

        if (requiredRole == null) {
            // Стартовый статус (TODO) — входящего шага нет, кандидатов по роли нет
            return List.of();
        }

        List<Object[]> results = userRepository.findUsersWithActiveTaskCountByRole(requiredRole);

        UUID currentTechnicianId = (task.getDentalTechnician() != null)
                ? task.getDentalTechnician().getId() : null;

        return results.stream()
                .map(row -> {
                    User user = (User) row[0];
                    Long count = (Long) row[1];
                    return new UserAssignmentDto(
                            user.getId(),
                            user.getName(),
                            count,
                            user.getId().equals(currentTechnicianId)
                    );
                })
                .sorted(Comparator.comparing(UserAssignmentDto::activeTaskCount))
                .collect(Collectors.toList());
    }


    @Transactional(readOnly = true)
    public List<AssignableStatusDto> getAssignableStatusesForWorkType(UUID workTypeId) {
        return taskStatusAssignmentService.getAssignableStatuses(workTypeId);
    }

    @Transactional(readOnly = true)
    public TaskAssignmentPlanDto getAssignmentPlan(UUID taskId) {
        OrderTask task = orderTaskRepository.findById(taskId)
                .orElseThrow(() -> new OrderTaskNotFoundException(taskId));
        return taskStatusAssignmentService.getAssignmentPlan(task);
    }

    @Transactional
    public TaskAssignmentPlanDto updateAssignmentPlan(UUID taskId, TaskAssignmentUpdateRequestDto request) {
        OrderTask task = orderTaskRepository.findById(taskId)
                .orElseThrow(() -> new OrderTaskNotFoundException(taskId));

        taskStatusAssignmentService.updateAssignmentPlan(
                task,
                request.assignmentMode(),
                request.statusAssignees()
        );
        orderTaskRepository.save(task);
        eventPublisher.publishEvent(new DashboardEventDto(
                "TASK_ASSIGNMENT_UPDATED", task.getId(),
                task.getStatus() != null ? task.getStatus().getCode() : null));
        return taskStatusAssignmentService.getAssignmentPlan(task);
    }

    // Общий приватный метод для построения Канбан-доски сотрудника (избавляет от дублирования кода)
    private EmployeeKanbanBoardDto buildEmployeeBoard(List<OrderTask> tasks, User user) {
        if (tasks.isEmpty()) {
            return new EmployeeKanbanBoardDto(
                    new KanbanColumnDto("PREVIOUS", "Предыдущий этап", 0, List.of()),
                    new KanbanColumnDto("CURRENT", "В работе (Ваш этап)", 0, List.of()),
                    new KanbanColumnDto("NEXT", "Следующий этап", 0, List.of())
            );
        }

        Set<String> userRoleCodes = user.getRoles().stream()
                .map(Role::getCode)
                .collect(Collectors.toSet());

        List<WorkflowStep> allWorkflowSteps = workflowStepRepository.findAll();

        Set<UUID> currentStatusIds = allWorkflowSteps.stream()
                .filter(step -> userRoleCodes.contains(step.getRequiredRole()))
                .map(step -> step.getFromStatus().getId())
                .collect(Collectors.toSet());

        Set<UUID> previousStatusIds = allWorkflowSteps.stream()
                .filter(step -> currentStatusIds.contains(step.getToStatus().getId()))
                .map(step -> step.getFromStatus().getId())
                .filter(id -> !currentStatusIds.contains(id))
                .collect(Collectors.toSet());

        Set<UUID> nextStatusIds = allWorkflowSteps.stream()
                .filter(step -> currentStatusIds.contains(step.getFromStatus().getId()))
                .map(step -> step.getToStatus().getId())
                .filter(id -> !currentStatusIds.contains(id))
                .collect(Collectors.toSet());

        List<OrderTaskDto> mappedTasks = tasks.stream()
                .map(task -> {
                    List<UUID> allowedNextStatuses = allWorkflowSteps.stream()
                            .filter(step -> step.getWorkType().getCode().equals(task.getWorkType().getCode()))
                            .filter(step -> step.getFromStatus().getId().equals(task.getStatus().getId()))
                            .filter(step -> userRoleCodes.contains(step.getRequiredRole()))
                            .map(step -> step.getToStatus().getId())
                            .toList();

                    return new OrderTaskDto(
                            task.getId(), task.getOrder().getId(), task.getWorkType().getName(),
                            task.getWorkType().getCode(), materialIds(task), materialNames(task),
                            task.getColor().getCode(), task.getQuantity(), task.getTotalTask(),
                            task.getStatus().getName(), task.getStatus().getCode(),
                            task.getDentalTechnician() != null ? task.getDentalTechnician().getName() : "Не назначен",
                            new ArrayList<>(task.getToothNumbers()), allowedNextStatuses);
                })
                .toList();

        List<OrderTaskDto> previousTasks = new ArrayList<>();
        List<OrderTaskDto> currentTasks = new ArrayList<>();
        List<OrderTaskDto> nextTasks = new ArrayList<>();

        for (int i = 0; i < tasks.size(); i++) {
            OrderTask task = tasks.get(i);
            OrderTaskDto dto = mappedTasks.get(i);
            UUID statusId = task.getStatus().getId();

            if (currentStatusIds.contains(statusId)) {
                if (task.getDentalTechnician() == null || Objects.equals(task.getDentalTechnician().getId(), user.getId())) {
                    currentTasks.add(dto);
                }
            } else if (previousStatusIds.contains(statusId)) {
                previousTasks.add(dto);
            } else if (nextStatusIds.contains(statusId)) {
                nextTasks.add(dto);
            }
        }

        return new EmployeeKanbanBoardDto(
                new KanbanColumnDto("PREVIOUS", "Предыдущий этап (На подходе / На исправление)", previousTasks.size(), previousTasks),
                new KanbanColumnDto("CURRENT", "Текущий этап (В вашей работе)", currentTasks.size(), currentTasks),
                new KanbanColumnDto("NEXT", "Следующий этап (Передано дальше)", nextTasks.size(), nextTasks)
        );
    }

    private User findActiveUser(UUID userId) {
        if (userId == null) {
            throw new UserNotFoundException((UUID) null);
        }
        return userRepository.findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }

    private Set<Material> resolveMaterials(List<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("Задача должна содержать хотя бы один материал");
        }
        List<Material> found = materialRepository
                .findAllByIdInAndIsActiveTrueAndDeletedAtIsNull(new LinkedHashSet<>(ids));
        Map<UUID, Material> byId = found.stream().collect(Collectors.toMap(Material::getId, m -> m));
        LinkedHashSet<Material> result = new LinkedHashSet<>();
        for (UUID id : ids) {
            Material material = byId.get(id);
            if (material == null) {
                throw new DictionaryEntityNotFoundException("Материал", id);
            }
            if (!result.add(material)) {
                throw new IllegalArgumentException("Материал не должен повторяться в одной задаче: " + id);
            }
        }
        return result;
    }

    private Set<UUID> materialIdSet(OrderTask task) {
        return new LinkedHashSet<>(materialIds(task));
    }

    private List<UUID> materialIds(OrderTask task) {
        return task.getMaterials().stream().sorted(Comparator.comparing(Material::getName))
                .map(Material::getId).toList();
    }

    private List<String> materialNames(OrderTask task) {
        return task.getMaterials().stream().map(Material::getName).sorted().toList();
    }
}

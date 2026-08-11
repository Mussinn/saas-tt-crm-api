package kz.teethtech.crm.domain.order.service;

import kz.teethtech.crm.domain.dictionary.exception.DictionaryEntityNotFoundException;
import kz.teethtech.crm.domain.dictionary.repository.WorkTypeRepository;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.identity.repository.UserRepository;
import kz.teethtech.crm.domain.order.dto.AssignableStatusDto;
import kz.teethtech.crm.domain.order.dto.StatusAssigneeDto;
import kz.teethtech.crm.domain.order.dto.StatusAssigneeRequestDto;
import kz.teethtech.crm.domain.order.dto.TaskAssignmentPlanDto;
import kz.teethtech.crm.domain.order.dto.UserAssignmentDto;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.entity.OrderTaskStatusAssignee;
import kz.teethtech.crm.domain.order.enums.AssignmentMode;
import kz.teethtech.crm.domain.order.exception.InvalidAssignmentPlanException;
import kz.teethtech.crm.domain.order.repository.OrderTaskStatusAssigneeRepository;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.domain.workflow.entity.WorkflowStep;
import kz.teethtech.crm.domain.workflow.repository.OrderStatusRepository;
import kz.teethtech.crm.domain.workflow.repository.WorkflowStepRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TaskStatusAssignmentService {

    private final WorkflowStepRepository workflowStepRepository;
    private final WorkTypeRepository workTypeRepository;
    private final UserRepository userRepository;
    private final OrderStatusRepository orderStatusRepository;
    private final OrderTaskStatusAssigneeRepository statusAssigneeRepository;

    @Transactional(readOnly = true)
    public List<AssignableStatusDto> getAssignableStatuses(UUID workTypeId) {
        if (!workTypeRepository.existsById(workTypeId)) {
            throw new DictionaryEntityNotFoundException("Вид работы", workTypeId);
        }

        List<WorkflowStep> steps = workflowStepRepository.findAllByWorkTypeIdWithRelations(workTypeId);
        if (steps.isEmpty()) {
            return List.of();
        }

        Map<UUID, WorkflowStep> stepFromStatus = outgoingStepByFromStatus(steps);
        Set<UUID> assignableIds = resolveAssignableStatusIds(steps);

        return assignableIds.stream()
                .map(stepFromStatus::get)
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(s -> Optional.ofNullable(s.getSortOrder()).orElse(0)))
                .map(step -> {
                    OrderStatus status = step.getFromStatus();
                    List<UserAssignmentDto> eligible = userRepository
                            .findUsersWithActiveTaskCountByRole(step.getRequiredRole())
                            .stream()
                            .map(row -> new UserAssignmentDto(
                                    ((User) row[0]).getId(),
                                    ((User) row[0]).getName(),
                                    (Long) row[1],
                                    false
                            ))
                            .sorted(Comparator.comparing(UserAssignmentDto::activeTaskCount))
                            .toList();

                    return new AssignableStatusDto(
                            status.getId(),
                            status.getCode(),
                            status.getName(),
                            step.getRequiredRole(),
                            step.getSortOrder(),
                            eligible
                    );
                })
                .toList();
    }

    /**
     * Сохраняет plan ответственных при PREASSIGNED.
     * При replaceExisting=true сначала очищает старые назначения (для update).
     * При AUTO очищает план и ставит режим AUTO.
     */
    @Transactional
    public void applyAssignmentPlan(
            OrderTask task,
            AssignmentMode mode,
            List<StatusAssigneeRequestDto> plan,
            boolean replaceExisting
    ) {
        AssignmentMode resolvedMode = mode != null ? mode : AssignmentMode.AUTO;
        task.setAssignmentMode(resolvedMode);

        if (replaceExisting || resolvedMode == AssignmentMode.AUTO) {
            clearStatusAssignees(task);
        }

        if (resolvedMode == AssignmentMode.AUTO) {
            return;
        }

        List<AssignableStatusDto> required = getAssignableStatuses(task.getWorkType().getId());
        if (required.isEmpty()) {
            return;
        }

        if (plan == null || plan.isEmpty()) {
            throw new InvalidAssignmentPlanException(
                    "Для режима PREASSIGNED нужно назначить ответственных на все промежуточные статусы"
            );
        }

        Map<UUID, UUID> planMap = plan.stream()
                .collect(Collectors.toMap(
                        StatusAssigneeRequestDto::statusId,
                        StatusAssigneeRequestDto::userId,
                        (a, b) -> {
                            throw new InvalidAssignmentPlanException(
                                    "Дублируется назначение для одного статуса"
                            );
                        }
                ));

        Set<UUID> requiredIds = required.stream()
                .map(AssignableStatusDto::statusId)
                .collect(Collectors.toSet());

        Set<UUID> missing = new LinkedHashSet<>(requiredIds);
        missing.removeAll(planMap.keySet());
        if (!missing.isEmpty()) {
            String names = required.stream()
                    .filter(s -> missing.contains(s.statusId()))
                    .map(AssignableStatusDto::statusName)
                    .collect(Collectors.joining(", "));
            throw new InvalidAssignmentPlanException(
                    "Не назначены ответственные для статусов: " + names
            );
        }

        Set<UUID> extra = new LinkedHashSet<>(planMap.keySet());
        extra.removeAll(requiredIds);
        if (!extra.isEmpty()) {
            throw new InvalidAssignmentPlanException(
                    "Переданы назначения для статусов вне промежуточных этапов workflow"
            );
        }

        Map<UUID, String> requiredRoleByStatus = required.stream()
                .collect(Collectors.toMap(AssignableStatusDto::statusId, AssignableStatusDto::requiredRole));

        Map<UUID, OrderStatus> statusMap = orderStatusRepository.findAllById(requiredIds).stream()
                .collect(Collectors.toMap(OrderStatus::getId, Function.identity()));

        Set<UUID> userIds = new HashSet<>(planMap.values());
        Map<UUID, User> userMap = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        if (userMap.size() != userIds.size()) {
            throw new InvalidAssignmentPlanException("Один или несколько сотрудников не найдены");
        }

        for (Map.Entry<UUID, UUID> entry : planMap.entrySet()) {
            UUID statusId = entry.getKey();
            User user = userMap.get(entry.getValue());
            String requiredRole = requiredRoleByStatus.get(statusId);

            boolean hasRole = user.getRoles() != null && user.getRoles().stream()
                    .anyMatch(role -> role.getCode().equals(requiredRole));
            if (!hasRole) {
                throw new InvalidAssignmentPlanException(
                        "Сотрудник «" + user.getName() + "» не имеет роли " + requiredRole
                                + " для статуса «" + statusMap.get(statusId).getName() + "»"
                );
            }

            OrderTaskStatusAssignee assignee = new OrderTaskStatusAssignee();
            assignee.setStatus(statusMap.get(statusId));
            assignee.setUser(user);
            task.addStatusAssignee(assignee);
        }
    }

    /** Обратная совместимость: create без replace. */
    @Transactional
    public void applyAssignmentPlan(OrderTask task, AssignmentMode mode, List<StatusAssigneeRequestDto> plan) {
        applyAssignmentPlan(task, mode, plan, false);
    }

    @Transactional
    public void replaceAssignmentPlan(OrderTask task, AssignmentMode mode, List<StatusAssigneeRequestDto> plan) {
        applyAssignmentPlan(task, mode, plan, true);
    }

    /**
     * Частично обновляет план назначений.
     * Переданные статусы обновляются или добавляются, назначения для остальных статусов сохраняются.
     * При переключении в AUTO весь план очищается.
     */
    @Transactional
    public void updateAssignmentPlan(
            OrderTask task,
            AssignmentMode mode,
            List<StatusAssigneeRequestDto> updates
    ) {
        AssignmentMode resolvedMode = mode != null ? mode : AssignmentMode.AUTO;
        task.setAssignmentMode(resolvedMode);

        if (resolvedMode == AssignmentMode.AUTO) {
            clearStatusAssignees(task);
            return;
        }

        List<AssignableStatusDto> required = getAssignableStatuses(task.getWorkType().getId());
        if (required.isEmpty()) {
            return;
        }

        List<StatusAssigneeRequestDto> safeUpdates = updates != null ? updates : List.of();
        Map<UUID, UUID> updateMap = safeUpdates.stream()
                .collect(Collectors.toMap(
                        StatusAssigneeRequestDto::statusId,
                        StatusAssigneeRequestDto::userId,
                        (a, b) -> {
                            throw new InvalidAssignmentPlanException(
                                    "Дублируется назначение для одного статуса"
                            );
                        },
                        LinkedHashMap::new
                ));

        Set<UUID> requiredIds = required.stream()
                .map(AssignableStatusDto::statusId)
                .collect(Collectors.toSet());

        Set<UUID> extra = new LinkedHashSet<>(updateMap.keySet());
        extra.removeAll(requiredIds);
        if (!extra.isEmpty()) {
            throw new InvalidAssignmentPlanException(
                    "Переданы назначения для статусов вне промежуточных этапов workflow"
            );
        }

        Map<UUID, String> requiredRoleByStatus = required.stream()
                .collect(Collectors.toMap(AssignableStatusDto::statusId, AssignableStatusDto::requiredRole));
        Map<UUID, OrderStatus> statusMap = orderStatusRepository.findAllById(requiredIds).stream()
                .collect(Collectors.toMap(OrderStatus::getId, Function.identity()));

        Set<UUID> userIds = new HashSet<>(updateMap.values());
        Map<UUID, User> userMap = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        if (userMap.size() != userIds.size()) {
            throw new InvalidAssignmentPlanException("Один или несколько сотрудников не найдены");
        }

        // Загружаем актуальные назначения из БД: коллекция task может быть не инициализирована
        // или не отражать строки, созданные вне текущего persistence context.
        Map<UUID, OrderTaskStatusAssignee> existingByStatus = statusAssigneeRepository
                .findAllByOrderTaskId(task.getId())
                .stream()
                .collect(Collectors.toMap(a -> a.getStatus().getId(), Function.identity()));

        for (Map.Entry<UUID, UUID> entry : updateMap.entrySet()) {
            UUID statusId = entry.getKey();
            User user = userMap.get(entry.getValue());
            String requiredRole = requiredRoleByStatus.get(statusId);

            boolean hasRole = user.getRoles() != null && user.getRoles().stream()
                    .anyMatch(role -> role.getCode().equals(requiredRole));
            if (!hasRole) {
                throw new InvalidAssignmentPlanException(
                        "Сотрудник «" + user.getName() + "» не имеет роли " + requiredRole
                                + " для статуса «" + statusMap.get(statusId).getName() + "»"
                );
            }

            OrderTaskStatusAssignee existing = existingByStatus.get(statusId);
            if (existing != null) {
                existing.setUser(user);
            } else {
                OrderTaskStatusAssignee assignee = new OrderTaskStatusAssignee();
                assignee.setStatus(statusMap.get(statusId));
                assignee.setUser(user);
                task.addStatusAssignee(assignee);
                existingByStatus.put(statusId, assignee);
            }
        }

        Set<UUID> missing = new LinkedHashSet<>(requiredIds);
        missing.removeAll(existingByStatus.keySet());
        if (!missing.isEmpty()) {
            String names = required.stream()
                    .filter(s -> missing.contains(s.statusId()))
                    .map(AssignableStatusDto::statusName)
                    .collect(Collectors.joining(", "));
            throw new InvalidAssignmentPlanException(
                    "Не назначены ответственные для статусов: " + names
            );
        }
    }

    @Transactional(readOnly = true)
    public TaskAssignmentPlanDto getAssignmentPlan(OrderTask task) {
        AssignmentMode mode = task.getAssignmentMode() != null
                ? task.getAssignmentMode()
                : AssignmentMode.AUTO;

        List<StatusAssigneeDto> assignees = statusAssigneeRepository.findAllByOrderTaskId(task.getId())
                .stream()
                .sorted(Comparator.comparing(
                        a -> Optional.ofNullable(a.getStatus().getSortOrder()).orElse(0)))
                .map(a -> new StatusAssigneeDto(
                        a.getStatus().getId(),
                        a.getStatus().getCode(),
                        a.getStatus().getName(),
                        a.getUser().getId(),
                        a.getUser().getName()
                ))
                .toList();

        return new TaskAssignmentPlanDto(mode, assignees);
    }

    private void clearStatusAssignees(OrderTask task) {
        if (task.getStatusAssignees() != null) {
            task.getStatusAssignees().clear();
        }
    }

    @Transactional(readOnly = true)
    public Optional<User> findPlannedAssignee(UUID taskId, UUID statusId) {
        return statusAssigneeRepository.findByOrderTaskIdAndStatusId(taskId, statusId)
                .map(OrderTaskStatusAssignee::getUser);
    }

    /**
     * Порядок: явный assignedUserId → план PREASSIGNED → AUTO (наименьшая нагрузка).
     */
    @Transactional(readOnly = true)
    public Optional<User> resolveAssigneeForTransition(
            OrderTask task,
            OrderStatus fromStatus,
            OrderStatus toStatus,
            UUID explicitUserId,
            java.util.function.Function<String, User> autoAssignByRole
    ) {
        if (explicitUserId != null) {
            return Optional.ofNullable(
                    userRepository.findById(explicitUserId)
                            .orElseThrow(() -> new InvalidAssignmentPlanException(
                                    "Пользователь не найден: " + explicitUserId))
            );
        }

        if (task.getAssignmentMode() == AssignmentMode.PREASSIGNED && task.getId() != null) {
            Optional<User> planned = findPlannedAssignee(task.getId(), toStatus.getId());
            if (planned.isPresent()) {
                return planned;
            }
        }

        String requiredRole = workflowStepRepository
                .findByWorkType_CodeAndFromStatus_IdAndToStatus_Id(
                        task.getWorkType().getCode(),
                        fromStatus.getId(),
                        toStatus.getId()
                )
                .map(WorkflowStep::getRequiredRole)
                .orElse(null);

        if (requiredRole != null && autoAssignByRole != null) {
            return Optional.ofNullable(autoAssignByRole.apply(requiredRole));
        }
        return Optional.empty();
    }

    /**
     * Промежуточные статусы = все toStatus минус терминальные (нет исходящих переходов).
     * Начальный (только from, никогда to) и финальный (ORDER_CLOSED и т.п.) исключаются.
     */
    public Set<UUID> resolveAssignableStatusIds(List<WorkflowStep> steps) {
        Set<UUID> fromIds = steps.stream()
                .map(s -> s.getFromStatus().getId())
                .collect(Collectors.toSet());
        Set<UUID> toIds = steps.stream()
                .map(s -> s.getToStatus().getId())
                .collect(Collectors.toSet());

        Set<UUID> terminal = new HashSet<>(toIds);
        terminal.removeAll(fromIds);

        Set<UUID> assignable = new HashSet<>(toIds);
        assignable.removeAll(terminal);
        return assignable;
    }

    /** Ответственный за статус определяется ролью перехода ИЗ этого статуса. */
    private Map<UUID, WorkflowStep> outgoingStepByFromStatus(List<WorkflowStep> steps) {
        Map<UUID, WorkflowStep> result = new LinkedHashMap<>();
        steps.stream()
                .sorted(Comparator.comparing(s -> Optional.ofNullable(s.getSortOrder()).orElse(0)))
                .forEach(step -> result.putIfAbsent(step.getFromStatus().getId(), step));
        return result;
    }
}

package kz.teethtech.crm.domain.workflow;

import kz.teethtech.crm.domain.dictionary.entity.WorkType;
import kz.teethtech.crm.domain.dictionary.repository.WorkTypeRepository;
import kz.teethtech.crm.domain.identity.entity.Role;
import kz.teethtech.crm.domain.identity.repository.RoleRepository;
import kz.teethtech.crm.domain.workflow.entity.WorkflowStep;
import kz.teethtech.crm.domain.workflow.repository.WorkflowStepRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Fail-fast проверка справочников workflow после выполнения Flyway.
 * Статусы и виды работ намеренно не являются enum: их можно расширять через БД,
 * пока каждая активная цепочка остается целостной.
 */
@Component
@RequiredArgsConstructor
public class WorkflowDataIntegrityValidator implements ApplicationRunner {

    private final WorkTypeRepository workTypeRepository;
    private final WorkflowStepRepository workflowStepRepository;
    private final RoleRepository roleRepository;

    @Override
    @Transactional(readOnly = true)
    public void run(ApplicationArguments args) {
        List<WorkType> activeWorkTypes = workTypeRepository.findAllByIsActiveTrue().stream()
                .filter(workType -> workType.getDeletedAt() == null)
                .toList();
        List<WorkflowStep> steps = workflowStepRepository.findAllActiveWithRelations();
        Set<String> roleCodes = roleRepository.findAll().stream()
                .map(Role::getCode)
                .collect(Collectors.toSet());

        Map<String, List<WorkflowStep>> stepsByWorkType = steps.stream()
                .collect(Collectors.groupingBy(step -> step.getWorkType().getCode()));
        List<String> errors = new ArrayList<>();

        for (WorkType workType : activeWorkTypes) {
            validateChain(workType.getCode(), stepsByWorkType.getOrDefault(workType.getCode(), List.of()), roleCodes, errors);
        }

        if (!errors.isEmpty()) {
            throw new IllegalStateException("Некорректная конфигурация workflow:\n - " + String.join("\n - ", errors));
        }
    }

    private void validateChain(
            String workTypeCode,
            List<WorkflowStep> sourceSteps,
            Set<String> roleCodes,
            List<String> errors
    ) {
        if (sourceSteps.isEmpty()) {
            errors.add(workTypeCode + ": отсутствуют шаги");
            return;
        }

        List<WorkflowStep> steps = sourceSteps.stream()
                .sorted(Comparator.comparing(WorkflowStep::getSortOrder, Comparator.nullsLast(Integer::compareTo)))
                .toList();
        Set<Integer> sortOrders = new HashSet<>();

        for (WorkflowStep step : steps) {
            if (step.getSortOrder() == null || step.getSortOrder() < 1) {
                errors.add(workTypeCode + ": sort_order должен быть положительным");
            } else if (!sortOrders.add(step.getSortOrder())) {
                errors.add(workTypeCode + ": повторяется sort_order=" + step.getSortOrder());
            }
            if (step.getFromStatus().getId().equals(step.getToStatus().getId())) {
                errors.add(workTypeCode + ": переход " + step.getFromStatus().getCode() + " ведет сам в себя");
            }
            if (!roleCodes.contains(step.getRequiredRole())) {
                errors.add(workTypeCode + ": роль " + step.getRequiredRole() + " отсутствует в t_roles");
            }
        }

        if (!steps.get(0).getFromStatus().isInitial()) {
            errors.add(workTypeCode + ": первый статус должен иметь is_initial=true");
        }
        if (!steps.get(steps.size() - 1).getToStatus().isTerminal()) {
            errors.add(workTypeCode + ": последний статус должен иметь is_terminal=true");
        }

        for (int index = 1; index < steps.size(); index++) {
            WorkflowStep previous = steps.get(index - 1);
            WorkflowStep current = steps.get(index);
            if (!previous.getToStatus().getId().equals(current.getFromStatus().getId())) {
                errors.add(workTypeCode + ": разрыв между sort_order=" + previous.getSortOrder()
                        + " (" + previous.getToStatus().getCode() + ") и sort_order=" + current.getSortOrder()
                        + " (" + current.getFromStatus().getCode() + ")");
            }
        }
    }
}

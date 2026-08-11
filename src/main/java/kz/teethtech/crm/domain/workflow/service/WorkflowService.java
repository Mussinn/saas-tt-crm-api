package kz.teethtech.crm.domain.workflow.service;

import kz.teethtech.crm.domain.identity.entity.Role;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.identity.exception.UserNotFoundException;
import kz.teethtech.crm.domain.identity.repository.UserRepository;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.exception.OrderTaskNotFoundException;
import kz.teethtech.crm.domain.workflow.entity.WorkflowStep;
import kz.teethtech.crm.domain.workflow.exception.InvalidStatusTransitionException;
import kz.teethtech.crm.domain.workflow.repository.WorkflowStepRepository;
import kz.teethtech.crm.domain.workflow.dto.OrderStatusDto;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Collections;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WorkflowService {
    private final WorkflowStepRepository workflowStepRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public boolean isTransitionAllowed(String workTypeCode, UUID fromStatusId, UUID toStatusId, Set<Role> userRoles) {
        Set<Role> safeUserRoles = userRoles == null ? Collections.emptySet() : userRoles;
        return workflowStepRepository.findByWorkType_CodeAndFromStatus_IdAndToStatus_Id(workTypeCode, fromStatusId, toStatusId)
                .map(step -> safeUserRoles.stream()
                        .anyMatch(role -> role.getCode().equals(step.getRequiredRole())))
                .orElse(false);
    }

    public List<OrderStatus> getAvailableTransitions(String workTypeName, UUID currentStatusId, Set<Role> userRoles) {
        Set<Role> safeUserRoles = userRoles == null ? Collections.emptySet() : userRoles;
        return workflowStepRepository.findByWorkType_NameAndFromStatus_Id(workTypeName, currentStatusId)
                .stream()
                .filter(step -> safeUserRoles.stream()
                        .anyMatch(role -> role.getCode().equals(step.getRequiredRole())))
                .map(WorkflowStep::getToStatus)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<OrderStatus> getAvailableTransitions(String workTypeName, UUID currentStatusId, UUID userId) {
        User user = userRepository.findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        return getAvailableTransitions(workTypeName, currentStatusId, user.getRoles());
    }

    @Transactional(readOnly = true)
    public String getRequiredRoleForTransition(String workTypeCode, UUID fromStatusId, UUID toStatusId) {
        return workflowStepRepository.findByWorkType_CodeAndFromStatus_IdAndToStatus_Id(workTypeCode, fromStatusId, toStatusId)
                .map(WorkflowStep::getRequiredRole)
                .orElse(null);
    }

    /**
     * Роль исполнителя текущего статуса = requiredRole шага, которым в этот статус входят.
     */
    @Transactional(readOnly = true)
    public Optional<String> getRequiredRoleForStatus(String workTypeCode, UUID statusId) {
        return workflowStepRepository.findIncomingSteps(workTypeCode, statusId).stream()
                .findFirst()
                .map(WorkflowStep::getRequiredRole);
    }

    @Transactional(readOnly = true)
    public List<OrderStatusDto> getOrderedStatuses() {
        List<OrderStatusDto> statusDtos = workflowStepRepository.findAllByOrderBySortOrderAsc()
                .stream()
                .map(step -> {
                    OrderStatus status = step.getToStatus();
                    return new OrderStatusDto(
                            status.getId(),
                            status.getCode(),
                            status.getName(),
                            status.getDescription(),
                            status.getSortOrder(),
                            status.getColorHex(),
                            status.isInitial(),
                            status.isTerminal(),
                            status.isReview()
                    );
                })
                .distinct()
                .collect(Collectors.toList());
        return statusDtos;
    }
}

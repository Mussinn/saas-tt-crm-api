package kz.teethtech.crm.domain.order.security;

import kz.teethtech.crm.domain.order.repository.OrderTaskRepository;
import kz.teethtech.crm.infrastructure.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component("taskAccessGuard")
@RequiredArgsConstructor
public class TaskAccessGuard {
    private final OrderTaskRepository taskRepository;

    public boolean canAccess(UUID taskId, Authentication authentication) {
        if (taskId == null || authentication == null || !authentication.isAuthenticated()) return false;
        boolean elevated = authentication.getAuthorities().stream()
                .map(a -> a.getAuthority())
                .anyMatch(role -> role.equals("ROLE_ADMIN") || role.equals("ROLE_DISPATCHER")
                        || role.equals("ROLE_CHIEF_TECHNICIAN"));
        if (elevated) return true;
        if (!(authentication.getPrincipal() instanceof CustomUserDetails principal)) return false;
        return taskRepository.existsByIdAndDentalTechnician_IdAndDeletedAtIsNull(taskId, principal.getId());
    }
}

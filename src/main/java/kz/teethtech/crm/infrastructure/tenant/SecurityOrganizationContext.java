package kz.teethtech.crm.infrastructure.tenant;

import kz.teethtech.crm.infrastructure.security.CustomUserDetails;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class SecurityOrganizationContext implements OrganizationContext {
    @Override
    public UUID getCurrentOrganizationId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof CustomUserDetails principal)
                || principal.getOrganizationId() == null) {
            throw new AccessDeniedException("Organization context is not available");
        }
        return principal.getOrganizationId();
    }
}

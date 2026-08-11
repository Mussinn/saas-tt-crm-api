package kz.teethtech.crm.infrastructure.tenant;

import kz.teethtech.crm.infrastructure.security.CustomUserDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecurityOrganizationContextTest {
    private final SecurityOrganizationContext context = new SecurityOrganizationContext();

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void readsOrganizationOnlyFromAuthenticatedPrincipal() {
        UUID organizationId = UUID.randomUUID();
        var principal = new CustomUserDetails(UUID.randomUUID(), "user@test.kz", "hash", List.of(),
                kz.teethtech.crm.domain.identity.enums.UserStatusEnum.ACTIVE, organizationId);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));

        assertThat(context.getCurrentOrganizationId()).isEqualTo(organizationId);
    }

    @Test
    void rejectsMissingContextInsteadOfUsingDefaultTenant() {
        assertThatThrownBy(context::getCurrentOrganizationId).isInstanceOf(AccessDeniedException.class);
    }
}

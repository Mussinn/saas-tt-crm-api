package kz.teethtech.crm.infrastructure.tenant;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import kz.teethtech.crm.domain.organization.entity.Organization;
import kz.teethtech.crm.shared.entity.BaseEntity;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.hibernate.Session;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.UUID;

@Aspect
@Component
@RequiredArgsConstructor
public class OrganizationFilterAspect {
    private final OrganizationContext organizationContext;

    @PersistenceContext
    private EntityManager entityManager;

    @Before("execution(* kz.teethtech.crm..*Repository.*(..)) && " +
            "!execution(* kz.teethtech.crm.domain.identity.repository.UserRepository.findByEmailWithRoles(..)) && " +
            "!execution(* kz.teethtech.crm.domain.identity.repository.UserRepository.findByIdWithRoles(..)) && " +
            "!within(kz.teethtech.crm.domain.organization.repository.OrganizationRepository)")
    public void enableOrganizationFilter(JoinPoint joinPoint) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return;
        }

        UUID organizationId = organizationContext.getCurrentOrganizationId();
        Session session = entityManager.unwrap(Session.class);
        session.enableFilter("organizationFilter").setParameter("organizationId", organizationId);

        for (Object argument : joinPoint.getArgs()) {
            assignOrganization(argument, organizationId);
        }
    }

    private void assignOrganization(Object value, UUID organizationId) {
        if (value instanceof BaseEntity entity && entity.getOrganization() == null) {
            entity.setOrganization(entityManager.getReference(Organization.class, organizationId));
        } else if (value instanceof Collection<?> values) {
            values.forEach(item -> assignOrganization(item, organizationId));
        }
    }
}

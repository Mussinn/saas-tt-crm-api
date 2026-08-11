package kz.teethtech.crm.shared.audit;

import jakarta.servlet.http.HttpServletRequest;
import kz.teethtech.crm.infrastructure.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.MDC;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Arrays;
import java.util.Set;
import java.util.UUID;

@Aspect @Component @RequiredArgsConstructor @Slf4j
public class BusinessAuditAspect {
    private static final Set<String> MUTATIONS = Set.of("POST", "PUT", "PATCH", "DELETE");
    private final BusinessAuditService auditService;

    @Around("within(@org.springframework.web.bind.annotation.RestController *)")
    public Object auditMutation(ProceedingJoinPoint joinPoint) throws Throwable {
        HttpServletRequest request = currentRequest();
        if (request == null || !MUTATIONS.contains(request.getMethod())) return joinPoint.proceed();
        try {
            Object result = joinPoint.proceed();
            persist(joinPoint, request, true, null);
            return result;
        } catch (Throwable error) {
            persist(joinPoint, request, false, error.getClass().getSimpleName());
            throw error;
        }
    }

    private void persist(ProceedingJoinPoint point, HttpServletRequest request, boolean success, String errorCode) {
        try {
            BusinessAuditEvent event = new BusinessAuditEvent();
            var authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails user) {
                event.setActorUserId(user.getId());
                event.setActorEmail(user.getUsername());
            }
            String controller = point.getSignature().getDeclaringType().getSimpleName();
            event.setAction(controller + "." + point.getSignature().getName());
            event.setResourceType(controller.replace("Controller", ""));
            event.setResourceId(Arrays.stream(point.getArgs()).filter(UUID.class::isInstance)
                    .map(String::valueOf).findFirst().orElse(null));
            event.setHttpMethod(request.getMethod());
            event.setRequestPath(request.getRequestURI());
            event.setRequestId(MDC.get("requestId"));
            event.setIpAddress(clientIp(request));
            event.setSuccess(success);
            event.setErrorCode(errorCode);
            event.setMetadata("method=" + point.getSignature().toShortString());
            auditService.record(event);
        } catch (RuntimeException auditFailure) {
            log.error("Не удалось записать бизнес-аудит operation={}", point.getSignature().toShortString(), auditFailure);
        }
    }

    private HttpServletRequest currentRequest() {
        var attributes = RequestContextHolder.getRequestAttributes();
        return attributes instanceof ServletRequestAttributes servlet ? servlet.getRequest() : null;
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        String value = forwarded == null || forwarded.isBlank() ? request.getRemoteAddr() : forwarded.split(",", 2)[0].trim();
        return value.substring(0, Math.min(64, value.length()));
    }
}

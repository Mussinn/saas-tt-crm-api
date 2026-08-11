package kz.teethtech.crm.shared.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/** Логирует все публичные операции доменных сервисов, не раскрывая DTO, пароли и токены. */
@Aspect
@Component
@Slf4j
public class ServiceLoggingAspect {

    @Around("execution(public * kz.teethtech.crm.domain..service..*(..))")
    public Object logServiceCall(ProceedingJoinPoint joinPoint) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String operation = signature.getDeclaringType().getSimpleName() + "." + signature.getName();
        long startedAt = System.nanoTime();
        log.info("SERVICE_START operation={}", operation);
        try {
            Object result = joinPoint.proceed();
            long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
            log.info("SERVICE_SUCCESS operation={} durationMs={}", operation, elapsedMs);
            return result;
        } catch (Throwable error) {
            long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
            log.error("SERVICE_ERROR operation={} durationMs={} errorType={} message={}",
                    operation, elapsedMs, error.getClass().getSimpleName(), error.getMessage());
            throw error;
        }
    }
}

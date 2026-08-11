package kz.teethtech.crm.shared.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/** Логи крупных фоновых границ: доменные listeners и scheduled jobs. */
@Aspect
@Component
@Slf4j
public class BackgroundOperationLoggingAspect {

    @Around("execution(* kz.teethtech.crm.domain..listener..*(..)) || @annotation(org.springframework.scheduling.annotation.Scheduled)")
    public Object logBackgroundOperation(ProceedingJoinPoint joinPoint) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String operation = signature.getDeclaringType().getSimpleName() + "." + signature.getName();
        long startedAt = System.nanoTime();
        log.info("BACKGROUND_START operation={}", operation);
        try {
            Object result = joinPoint.proceed();
            log.info("BACKGROUND_SUCCESS operation={} durationMs={}", operation, elapsedMs(startedAt));
            return result;
        } catch (Throwable error) {
            log.error("BACKGROUND_ERROR operation={} durationMs={} errorType={} message={}",
                    operation, elapsedMs(startedAt), error.getClass().getSimpleName(), error.getMessage());
            throw error;
        }
    }

    private long elapsedMs(long startedAt) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
    }
}

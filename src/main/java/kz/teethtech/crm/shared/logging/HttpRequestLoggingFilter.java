package kz.teethtech.crm.shared.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@Slf4j
public class HttpRequestLoggingFilter extends OncePerRequestFilter {
    private static final String REQUEST_ID = "requestId";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String requestId = resolveRequestId(request);
        long startedAt = System.nanoTime();
        MDC.put(REQUEST_ID, requestId);
        response.setHeader("X-Request-Id", requestId);
        log.info("HTTP_START requestId={} method={} path={} queryPresent={}",
                requestId, request.getMethod(), request.getRequestURI(), request.getQueryString() != null);
        try {
            chain.doFilter(request, response);
        } catch (Exception error) {
            log.error("HTTP_ERROR requestId={} method={} path={} durationMs={} errorType={} message={}",
                    requestId, request.getMethod(), request.getRequestURI(), elapsedMs(startedAt),
                    error.getClass().getSimpleName(), error.getMessage());
            throw error;
        } finally {
            log.info("HTTP_FINISH requestId={} method={} path={} status={} durationMs={}",
                    requestId, request.getMethod(), request.getRequestURI(), response.getStatus(), elapsedMs(startedAt));
            MDC.remove(REQUEST_ID);
        }
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.contains("/actuator/health") || path.contains("/swagger-ui/") || path.contains("/api-docs");
    }

    private String resolveRequestId(HttpServletRequest request) {
        String supplied = request.getHeader("X-Request-Id");
        return supplied == null || supplied.isBlank() || supplied.length() > 100
                ? UUID.randomUUID().toString()
                : supplied;
    }

    private long elapsedMs(long startedAt) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
    }
}

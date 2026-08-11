package kz.teethtech.crm.infrastructure.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class PublicEndpointRateLimitFilter extends OncePerRequestFilter {
    private final ObjectMapper objectMapper;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    @Value("${app.security.rate-limit.auth-per-minute:20}") private int authLimit;
    @Value("${app.security.rate-limit.integration-per-minute:120}") private int integrationLimit;

    public PublicEndpointRateLimitFilter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!"POST".equalsIgnoreCase(request.getMethod())) return true;
        String path = request.getRequestURI();
        return !(path.endsWith("/auth/login") || path.endsWith("/auth/sessions")
                || path.endsWith("/auth/sessions/refresh")
                || path.endsWith("/integrations/incoming-requests")
                || path.endsWith("/integrations/telegram/webhook"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        boolean integration = path.endsWith("/integrations/incoming-requests")
                || path.endsWith("/integrations/telegram/webhook");
        int limit = integration ? integrationLimit : authLimit;
        String key = (integration ? "integration:" : "auth:") + clientIp(request);
        long minute = Instant.now().getEpochSecond() / 60;
        Window window = windows.compute(key, (ignored, current) ->
                current == null || current.minute != minute ? new Window(minute) : current);
        if (window.count.incrementAndGet() > Math.max(1, limit)) {
            response.setStatus(429);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.setHeader("Retry-After", "60");
            objectMapper.writeValue(response.getWriter(), Map.of(
                    "status", 429, "code", "RATE_LIMIT", "message", "Слишком много запросов. Повторите позже"));
            return;
        }
        if (windows.size() > 10_000) windows.entrySet().removeIf(e -> e.getValue().minute < minute - 1);
        chain.doFilter(request, response);
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        return forwarded == null || forwarded.isBlank() ? request.getRemoteAddr() : forwarded.split(",", 2)[0].trim();
    }

    private static final class Window {
        private final long minute;
        private final AtomicInteger count = new AtomicInteger();
        private Window(long minute) { this.minute = minute; }
    }
}

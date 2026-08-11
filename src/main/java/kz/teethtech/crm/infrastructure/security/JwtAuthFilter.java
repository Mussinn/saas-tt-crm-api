package kz.teethtech.crm.infrastructure.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kz.teethtech.crm.infrastructure.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final CustomUserDetailsService userDetailsService;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7).trim();
            try {
                if (token.isEmpty() || !jwtUtil.validateToken(token)) {
                    writeUnauthorized(response, "JWT недействителен или истёк");
                    return;
                }
                java.util.UUID userId = jwtUtil.extractUserId(token);
                java.util.UUID organizationId = jwtUtil.extractOrganizationId(token);
                if (SecurityContextHolder.getContext().getAuthentication() != null) {
                    filterChain.doFilter(request, response);
                    return;
                }
                UserDetails userDetails = userDetailsService.loadUserById(userId);
                if (!(userDetails instanceof CustomUserDetails custom)
                        || !organizationId.equals(custom.getOrganizationId())) {
                    writeUnauthorized(response, "Организация в JWT больше не соответствует пользователю");
                    return;
                }
                List<SimpleGrantedAuthority> mappedAuthorities = userDetails.getAuthorities().stream()
                        .map(auth -> {
                            String role = auth.getAuthority();
                            return new SimpleGrantedAuthority(role.startsWith("ROLE_") ? role : "ROLE_" + role);
                        })
                        .toList();

                UsernamePasswordAuthenticationToken authToken =
                        new UsernamePasswordAuthenticationToken(
                                userDetails, null, mappedAuthorities
                        );

                authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authToken);
            } catch (JwtException | IllegalArgumentException e) {
                log.debug("Отклонён недействительный JWT: {}", e.getMessage());
                SecurityContextHolder.clearContext();
                writeUnauthorized(response, "JWT имеет неверную подпись, повреждён или истёк");
                return;
            } catch (org.springframework.security.core.AuthenticationException e) {
                SecurityContextHolder.clearContext();
                writeUnauthorized(response, "Пользователь из JWT не найден или недоступен");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        objectMapper.writeValue(response.getWriter(), Map.of(
                "status", HttpServletResponse.SC_UNAUTHORIZED,
                "code", "AUTH_401",
                "message", message
        ));
    }
}

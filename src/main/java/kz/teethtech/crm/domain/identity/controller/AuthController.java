package kz.teethtech.crm.domain.identity.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.identity.dto.LoginRequestDto;
import kz.teethtech.crm.domain.identity.dto.LoginResponseDto;
import kz.teethtech.crm.domain.identity.dto.AuthSessionRequest;
import kz.teethtech.crm.domain.identity.dto.AuthSessionResponse;
import kz.teethtech.crm.domain.identity.entity.Role;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.identity.service.UserService;
import kz.teethtech.crm.domain.identity.service.AuthSessionService;
import kz.teethtech.crm.infrastructure.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.servlet.http.HttpServletRequest;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("auth")
@RequiredArgsConstructor
@Tag(name = "0. Авторизация", description = "Аутентификация пользователей и получение JWT-токенов")
// Обрати внимание: мы НЕ вешаем сюда @SecurityRequirement, так как ручка публичная!
public class AuthController {

    private final UserService userService;
    private final JwtUtil jwtUtil;
    private final AuthSessionService authSessionService;

    @PostMapping("login")
    @Operation(
            summary = "Авторизация в системе (Login)",
            description = "🟢 **Доступ: Публичный (Анонимный)** \n\nПринимает email и пароль, валидирует их и возвращает JWT-токен, ID пользователя и его список ролей для фронтенда."
    )
    public ResponseEntity<LoginResponseDto> login(@Valid @RequestBody LoginRequestDto requestDto) {
        User user = userService.loginUser(requestDto.email(), requestDto.password());
        Set<String> roles = user.getRoles().stream()
                .map(Role::getCode)
                .collect(Collectors.toSet());
        String token = jwtUtil.generateToken(user.getId(), user.getOrganization().getId(), roles);

        LoginResponseDto loginResponseDto = new LoginResponseDto(
                user.getId(),
                user.getEmail(),
                token,
                roles
        );

        return ResponseEntity.status(HttpStatus.OK).body(loginResponseDto);
    }

    @PostMapping("sessions")
    @Operation(summary = "Создать access/refresh-сессию", description = "Рекомендуемый production-вход. Refresh token ротируется при каждом обновлении.")
    public ResponseEntity<AuthSessionResponse> createSession(
            @Valid @RequestBody LoginRequestDto request, HttpServletRequest http) {
        return ResponseEntity.ok(authSessionService.login(request.email(), request.password(),
                http.getHeader("User-Agent"), clientIp(http)));
    }

    @PostMapping("sessions/refresh")
    @Operation(summary = "Обновить JWT и ротировать refresh token")
    public ResponseEntity<AuthSessionResponse> refresh(
            @Valid @RequestBody AuthSessionRequest request, HttpServletRequest http) {
        return ResponseEntity.ok(authSessionService.refresh(request.refreshToken(),
                http.getHeader("User-Agent"), clientIp(http)));
    }

    @PostMapping("sessions/logout")
    @Operation(summary = "Завершить refresh-сессию")
    public ResponseEntity<Void> logout(@Valid @RequestBody AuthSessionRequest request) {
        authSessionService.logout(request.refreshToken());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("sessions/logout-all")
    @Operation(summary = "Завершить все сессии текущего пользователя")
    public ResponseEntity<Void> logoutEverywhere(
            @io.swagger.v3.oas.annotations.Parameter(hidden = true)
            @org.springframework.security.core.annotation.AuthenticationPrincipal(expression = "id") UUID userId) {
        authSessionService.logoutEverywhere(userId);
        return ResponseEntity.noContent().build();
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        return forwarded == null || forwarded.isBlank()
                ? request.getRemoteAddr()
                : forwarded.split(",", 2)[0].trim();
    }
}

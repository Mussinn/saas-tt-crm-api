package kz.teethtech.crm.domain.identity.service;

import kz.teethtech.crm.domain.identity.dto.AuthSessionResponse;
import kz.teethtech.crm.domain.identity.entity.RefreshSession;
import kz.teethtech.crm.domain.identity.entity.Role;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.identity.enums.UserStatusEnum;
import kz.teethtech.crm.domain.identity.exception.InvalidRefreshSessionException;
import kz.teethtech.crm.domain.identity.repository.RefreshSessionRepository;
import kz.teethtech.crm.infrastructure.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.ZonedDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthSessionService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final UserService userService;
    private final RefreshSessionRepository sessions;
    private final JwtUtil jwtUtil;

    @Value("${jwt.refresh-expiration:2592000000}")
    private long refreshExpirationMs;

    @Transactional
    public AuthSessionResponse login(String email, String password, String userAgent, String ipAddress) {
        User user = userService.loginUser(email, password);
        return create(user, userAgent, ipAddress);
    }

    @Transactional
    public AuthSessionResponse refresh(String rawToken, String userAgent, String ipAddress) {
        ZonedDateTime now = ZonedDateTime.now();
        RefreshSession current = sessions.findByTokenHash(hash(rawToken))
                .orElseThrow(InvalidRefreshSessionException::new);
        if (!current.isUsableAt(now) || !isLoginAllowed(current.getUser())) {
            throw new InvalidRefreshSessionException();
        }
        current.setRevokedAt(now);
        current.setLastUsedAt(now);
        IssuedSession issued = issue(current.getUser(), userAgent, ipAddress);
        current.setReplacedBy(issued.session());
        sessions.save(current);
        return response(current.getUser(), issued.rawToken());
    }

    @Transactional
    public void logout(String rawToken) {
        sessions.findByTokenHash(hash(rawToken)).ifPresent(session -> {
            if (session.getRevokedAt() == null) session.setRevokedAt(ZonedDateTime.now());
        });
    }

    @Transactional
    public int logoutEverywhere(UUID userId) {
        return sessions.revokeAllByUserId(userId, ZonedDateTime.now());
    }

    private AuthSessionResponse create(User user, String userAgent, String ipAddress) {
        IssuedSession issued = issue(user, userAgent, ipAddress);
        return response(user, issued.rawToken());
    }

    private IssuedSession issue(User user, String userAgent, String ipAddress) {
        byte[] bytes = new byte[48];
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        RefreshSession session = new RefreshSession();
        session.setUser(user);
        session.setTokenHash(hash(raw));
        session.setExpiresAt(ZonedDateTime.now().plusNanos(refreshExpirationMs * 1_000_000));
        session.setUserAgent(truncate(userAgent, 500));
        session.setIpAddress(truncate(ipAddress, 64));
        return new IssuedSession(sessions.save(session), raw);
    }

    private AuthSessionResponse response(User user, String refreshToken) {
        Set<String> roles = user.getRoles().stream().map(Role::getCode).collect(Collectors.toSet());
        return new AuthSessionResponse(user.getId(), user.getEmail(),
                jwtUtil.generateToken(user.getId(), user.getOrganization().getId(), roles),
                refreshToken, jwtUtil.getExpirationMs(), roles);
    }

    private boolean isLoginAllowed(User user) {
        return user.getDeletedAt() == null && user.getStatus() != UserStatusEnum.BLOCKED
                && user.getStatus() != UserStatusEnum.DISMISSED;
    }

    private String hash(String token) {
        if (token == null || token.isBlank()) throw new InvalidRefreshSessionException();
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private String truncate(String value, int max) {
        return value == null ? null : value.substring(0, Math.min(value.length(), max));
    }

    private record IssuedSession(RefreshSession session, String rawToken) {}
}

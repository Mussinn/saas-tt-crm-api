package kz.teethtech.crm.domain.notification.service;

import kz.teethtech.crm.domain.identity.exception.UserNotFoundException;
import kz.teethtech.crm.domain.identity.repository.UserRepository;
import kz.teethtech.crm.domain.integration.service.TelegramBotApi;
import kz.teethtech.crm.domain.integration.service.TelegramRuntimeSettings;
import kz.teethtech.crm.domain.notification.dto.TelegramLinkDto;
import kz.teethtech.crm.domain.notification.dto.TelegramLinkStatusDto;
import kz.teethtech.crm.domain.notification.entity.NotificationPreference;
import kz.teethtech.crm.domain.notification.exception.NotificationBusinessException;
import kz.teethtech.crm.domain.notification.repository.NotificationPreferenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service @RequiredArgsConstructor
public class TelegramLinkService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final StringRedisTemplate redis;
    private final NotificationPreferenceRepository preferences;
    private final UserRepository users;
    private final TelegramRuntimeSettings telegram;
    private final TelegramBotApi api;
    @Value("${app.integrations.telegram.link-ttl-minutes:10}") private long ttlMinutes;

    public TelegramLinkDto create(UUID userId) {
        if (!telegram.enabled()) throw new NotificationBusinessException("Telegram-бот не подключён");
        String username = telegram.botUsername();
        if (username == null) username = api.call(telegram.token(), "getMe", null).path("username").asText(null);
        if (username == null || username.isBlank()) throw new NotificationBusinessException("Не удалось определить username Telegram-бота");

        byte[] random = new byte[32]; RANDOM.nextBytes(random);
        String code = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        String hash = hash(code);
        Duration ttl = Duration.ofMinutes(Math.max(1, ttlMinutes));
        String previous = redis.opsForValue().get(userKey(userId));
        if (previous != null) redis.delete(tokenKey(previous));
        redis.opsForValue().set(tokenKey(hash), userId.toString(), ttl);
        redis.opsForValue().set(userKey(userId), hash, ttl);
        return new TelegramLinkDto("https://t.me/" + username.replaceFirst("^@", "") + "?start=" + code,
                Instant.now().plus(ttl));
    }

    @Transactional
    public boolean complete(String code, long chatId) {
        if (code == null || !code.matches("[A-Za-z0-9_-]{40,64}")) return false;
        String hash = hash(code);
        String value = redis.opsForValue().get(tokenKey(hash));
        if (value == null) return false;
        UUID userId;
        try { userId = UUID.fromString(value); }
        catch (IllegalArgumentException e) { return false; }
        String chat = Long.toString(chatId);
        preferences.findByTelegramChatId(chat).filter(p -> !p.getUserId().equals(userId)).ifPresent(existing -> {
            existing.setTelegramEnabled(false);
            existing.setTelegramChatId(null);
        });
        var user = users.findByIdAndDeletedAtIsNull(userId).orElseThrow(() -> new UserNotFoundException(userId));
        NotificationPreference preference = preferences.findById(userId).orElseGet(NotificationPreference::new);
        preference.setUser(user);
        preference.setUserId(userId);
        preference.setTelegramChatId(chat);
        preference.setTelegramEnabled(true);
        preferences.saveAndFlush(preference);
        redis.delete(tokenKey(hash));
        redis.delete(userKey(userId));
        return true;
    }

    @Transactional(readOnly = true)
    public TelegramLinkStatusDto status(UUID userId) {
        return preferences.findById(userId).map(p -> new TelegramLinkStatusDto(p.getTelegramChatId() != null,
                p.isTelegramEnabled(), mask(p.getTelegramChatId())))
                .orElse(new TelegramLinkStatusDto(false, false, null));
    }

    @Transactional
    public void unlink(UUID userId) {
        preferences.findById(userId).ifPresent(p -> { p.setTelegramEnabled(false); p.setTelegramChatId(null); });
        String hash = redis.opsForValue().getAndDelete(userKey(userId));
        if (hash != null) redis.delete(tokenKey(hash));
    }

    private String mask(String chatId) {
        if (chatId == null) return null;
        int visible = Math.min(4, chatId.length());
        return "•".repeat(Math.max(0, chatId.length() - visible)) + chatId.substring(chatId.length() - visible);
    }
    private String hash(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (Exception e) { throw new IllegalStateException(e); }
    }
    private String tokenKey(String hash) { return "telegram:link:token:" + hash; }
    private String userKey(UUID userId) { return "telegram:link:user:" + userId; }
}

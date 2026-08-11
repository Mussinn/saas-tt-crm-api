package kz.teethtech.crm.domain.notification.service;

import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.identity.repository.UserRepository;
import kz.teethtech.crm.domain.integration.service.TelegramBotApi;
import kz.teethtech.crm.domain.integration.service.TelegramRuntimeSettings;
import kz.teethtech.crm.domain.notification.repository.NotificationPreferenceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TelegramLinkServiceTest {
    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    @SuppressWarnings("unchecked") private final ValueOperations<String, String> values = mock(ValueOperations.class);
    private final NotificationPreferenceRepository preferences = mock(NotificationPreferenceRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final TelegramRuntimeSettings telegram = mock(TelegramRuntimeSettings.class);
    private final TelegramBotApi api = mock(TelegramBotApi.class);
    private final TelegramLinkService service = new TelegramLinkService(redis, preferences, users, telegram, api);

    @BeforeEach
    void setUp() throws Exception {
        when(redis.opsForValue()).thenReturn(values);
        var ttl = TelegramLinkService.class.getDeclaredField("ttlMinutes");
        ttl.setAccessible(true);
        ttl.setLong(service, 10);
    }

    @Test
    void createsOpaqueExpiringDeepLinkWithoutCallingTelegramWhenUsernameKnown() {
        UUID userId = UUID.randomUUID();
        when(telegram.enabled()).thenReturn(true);
        when(telegram.botUsername()).thenReturn("teethtech_bot");

        var result = service.create(userId);

        assertThat(result.url()).startsWith("https://t.me/teethtech_bot?start=");
        assertThat(result.url().substring(result.url().indexOf("start=") + 6)).hasSize(43);
        verify(values, times(2)).set(anyString(), anyString(), eq(Duration.ofMinutes(10)));
        verifyNoInteractions(api);
    }

    @Test
    void consumesCodeAndStoresChatIdForExactlyOneCrmUser() {
        UUID userId = UUID.randomUUID();
        String code = "A".repeat(43);
        User user = new User(); user.setId(userId);
        when(values.get(startsWith("telegram:link:token:"))).thenReturn(userId.toString()).thenReturn(null);
        when(preferences.findByTelegramChatId("1287832949")).thenReturn(Optional.empty());
        when(preferences.findById(userId)).thenReturn(Optional.empty());
        when(users.findByIdAndDeletedAtIsNull(userId)).thenReturn(Optional.of(user));

        assertThat(service.complete(code, 1287832949L)).isTrue();
        assertThat(service.complete(code, 1287832949L)).isFalse();
        verify(preferences, times(1)).saveAndFlush(argThat(p -> p.isTelegramEnabled()
                && "1287832949".equals(p.getTelegramChatId()) && userId.equals(p.getUserId())));
    }

    @Test
    void rejectsMalformedCodeWithoutTouchingRedis() {
        assertThat(service.complete("short", 1L)).isFalse();
        verify(values, never()).get(anyString());
    }
}

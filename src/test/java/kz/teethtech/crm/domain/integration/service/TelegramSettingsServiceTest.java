package kz.teethtech.crm.domain.integration.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import kz.teethtech.crm.domain.integration.dto.TelegramCommandDto;
import kz.teethtech.crm.domain.integration.dto.TelegramSettingsUpdateDto;
import kz.teethtech.crm.domain.integration.entity.TelegramBotSettings;
import kz.teethtech.crm.domain.integration.exception.TelegramIntegrationException;
import kz.teethtech.crm.domain.integration.repository.TelegramBotSettingsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TelegramSettingsServiceTest {
    private final TelegramBotSettingsRepository repository = mock(TelegramBotSettingsRepository.class);
    private final TelegramBotApi api = mock(TelegramBotApi.class);
    private final ObjectMapper json = new ObjectMapper();
    private final TelegramSecretCipher cipher = new TelegramSecretCipher("test-master-key-with-enough-entropy");
    private final TelegramSettingsService service = new TelegramSettingsService(repository, cipher, api, json);
    private TelegramBotSettings settings;

    @BeforeEach
    void setUp() {
        settings = new TelegramBotSettings();
        settings.setBotTokenEncrypted(cipher.encrypt("token"));
        settings.setWebhookSecretEncrypted(cipher.encrypt("secret"));
        settings.setWebhookUrl("https://crm.example.kz/api/v1/integrations/telegram/webhook");
        settings.setCommandsJson("[{\"command\":\"start\",\"description\":\"Создать заявку\"}]");
        when(repository.findById((short) 1)).thenReturn(Optional.of(settings));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        ObjectNode me = json.createObjectNode().put("username", "teethtech_bot");
        when(api.call(eq("token"), eq("getMe"), isNull())).thenReturn(me);
    }

    @Test
    void connectChecksBotThenCommandsThenWebhookThenPersists() {
        service.connect(UUID.randomUUID());

        InOrder order = inOrder(api, repository);
        order.verify(api).call(eq("token"), eq("getMe"), isNull());
        order.verify(api).call(eq("token"), eq("setMyCommands"), any());
        order.verify(api).call(eq("token"), eq("setWebhook"), any());
        order.verify(repository).save(settings);
    }

    @Test
    void rotatingActiveSecretUpdatesTelegramBeforeDatabase() {
        settings.setEnabled(true);
        service.regenerateSecret(UUID.randomUUID());

        InOrder order = inOrder(api, repository);
        order.verify(api).call(eq("token"), eq("setMyCommands"), any());
        order.verify(api).call(eq("token"), eq("setWebhook"), any());
        order.verify(repository).save(settings);
    }

    @Test
    void rejectsCommandsWithoutBackendHandler() {
        var request = new TelegramSettingsUpdateDto(false, null,
                List.of(new TelegramCommandDto("unknown", "Неизвестная команда")));

        assertThatThrownBy(() -> service.update(request, UUID.randomUUID()))
                .isInstanceOf(TelegramIntegrationException.class)
                .hasMessageContaining("не поддерживается backend");
        verifyNoInteractions(api);
    }
}

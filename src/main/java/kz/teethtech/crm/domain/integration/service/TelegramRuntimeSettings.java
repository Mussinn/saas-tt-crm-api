package kz.teethtech.crm.domain.integration.service;

import kz.teethtech.crm.domain.integration.repository.TelegramBotSettingsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
public class TelegramRuntimeSettings {
    private final TelegramBotSettingsRepository repository;
    private final TelegramSecretCipher cipher;
    @Value("${app.notifications.telegram-bot-token:}") private String legacyToken;
    @Value("${app.integrations.telegram.webhook-secret:}") private String legacyWebhookSecret;

    @Transactional(readOnly = true)
    public String token() {
        return repository.findById((short) 1).map(s -> cipher.decrypt(s.getBotTokenEncrypted()))
                .filter(v -> !v.isBlank()).orElse(legacyToken);
    }

    @Transactional(readOnly = true)
    public String webhookSecret() {
        return repository.findById((short) 1).map(s -> cipher.decrypt(s.getWebhookSecretEncrypted()))
                .filter(v -> !v.isBlank()).orElse(legacyWebhookSecret);
    }

    @Transactional(readOnly = true)
    public boolean enabled() {
        return repository.findById((short) 1).map(s -> s.isEnabled() && s.getBotTokenEncrypted() != null)
                .orElse(legacyToken != null && !legacyToken.isBlank());
    }

    @Transactional(readOnly = true)
    public String botUsername() {
        return repository.findById((short) 1).map(s -> s.getBotUsername()).filter(v -> !v.isBlank()).orElse(null);
    }
}


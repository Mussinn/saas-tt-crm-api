package kz.teethtech.crm.domain.integration.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import kz.teethtech.crm.domain.integration.dto.*;
import kz.teethtech.crm.domain.integration.entity.TelegramBotSettings;
import kz.teethtech.crm.domain.integration.exception.TelegramIntegrationException;
import kz.teethtech.crm.domain.integration.repository.TelegramBotSettingsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.security.SecureRandom;
import java.util.*;

@Service @RequiredArgsConstructor
public class TelegramSettingsService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final List<TelegramCommandDto> DEFAULT_COMMANDS = List.of(
            new TelegramCommandDto("start", "Создать заявку"), new TelegramCommandDto("cancel", "Отменить заполнение"));
    private final TelegramBotSettingsRepository repository;
    private final TelegramSecretCipher cipher;
    private final TelegramBotApi api;
    private final ObjectMapper json;

    @Transactional(readOnly = true)
    public TelegramSettingsDto get() { return dto(repository.findById((short) 1).orElse(null)); }

    @Transactional
    public TelegramSettingsDto updateToken(String suppliedToken, UUID actorId) {
        TelegramBotSettings settings = load();
        if (settings.isEnabled())
            throw new TelegramIntegrationException("Перед заменой bot token отключите текущего бота");
        String token = suppliedToken.trim();
        var me = api.call(token, "getMe", null);
        settings.setBotTokenEncrypted(cipher.encrypt(token));
        settings.setBotUsername(me.path("username").asText(null));
        settings.setUpdatedBy(actorId);
        return dto(repository.save(settings));
    }

    @Transactional
    public TelegramSettingsDto update(TelegramSettingsUpdateDto request, UUID actorId) {
        String url = normalizeWebhookUrl(request.webhookUrl());
        Set<String> unique = new HashSet<>();
        for (TelegramCommandDto command : request.commands()) {
            if (!Set.of("start", "cancel").contains(command.command()))
                throw new TelegramIntegrationException("Команда /" + command.command() + " не поддерживается backend");
            if (!unique.add(command.command())) throw new TelegramIntegrationException("Команда /" + command.command() + " указана несколько раз");
        }
        TelegramBotSettings settings = load();
        if (request.enabled() && settings.getBotTokenEncrypted() == null)
            throw new TelegramIntegrationException("Сначала настройте Telegram bot token");
        settings.setWebhookUrl(url);
        settings.setCommandsJson(writeCommands(request.commands()));
        if (request.enabled()) {
            requireConfigured(settings);
            register(settings, cipher.decrypt(settings.getWebhookSecretEncrypted()));
        } else if (settings.isEnabled()) {
            api.call(cipher.decrypt(settings.getBotTokenEncrypted()), "deleteWebhook", Map.of("drop_pending_updates", false));
        }
        settings.setEnabled(request.enabled());
        settings.setUpdatedBy(actorId);
        return dto(repository.save(settings));
    }

    @Transactional
    public TelegramSettingsDto regenerateSecret(UUID actorId) {
        byte[] bytes = new byte[32]; RANDOM.nextBytes(bytes);
        String secret = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        TelegramBotSettings settings = load();
        if (settings.isEnabled()) {
            requireConfigured(settings);
            register(settings, secret);
        }
        settings.setWebhookSecretEncrypted(cipher.encrypt(secret));
        settings.setUpdatedBy(actorId);
        return dto(repository.save(settings));
    }

    @Transactional
    public TelegramSettingsDto connect(UUID actorId) {
        TelegramBotSettings settings = requireConfigured();
        String secret = cipher.decrypt(settings.getWebhookSecretEncrypted());
        String token = cipher.decrypt(settings.getBotTokenEncrypted());
        var me = api.call(token, "getMe", null);
        register(settings, secret);
        settings.setBotUsername(me.path("username").asText(null));
        settings.setEnabled(true);
        settings.setUpdatedBy(actorId);
        return dto(repository.save(settings));
    }

    @Transactional
    public TelegramSettingsDto disconnect(UUID actorId) {
        TelegramBotSettings settings = load();
        if (settings.getBotTokenEncrypted() != null)
            api.call(cipher.decrypt(settings.getBotTokenEncrypted()), "deleteWebhook", Map.of("drop_pending_updates", false));
        settings.setEnabled(false);
        settings.setUpdatedBy(actorId);
        return dto(repository.save(settings));
    }

    @Transactional(readOnly = true)
    public void test(TelegramTestMessageDto request) {
        TelegramBotSettings settings = repository.findById((short) 1)
                .orElseThrow(() -> new TelegramIntegrationException("Telegram не настроен"));
        api.call(cipher.decrypt(settings.getBotTokenEncrypted()), "sendMessage", Map.of("chat_id", request.chatId(),
                "text", request.text() == null || request.text().isBlank() ? "✅ Telegram подключён к TeethTech CRM" : request.text()));
    }

    private TelegramBotSettings requireConfigured() {
        TelegramBotSettings settings = load();
        requireConfigured(settings);
        return settings;
    }

    private void requireConfigured(TelegramBotSettings settings) {
        if (settings.getBotTokenEncrypted() == null) throw new TelegramIntegrationException("Telegram bot token не настроен");
        if (settings.getWebhookSecretEncrypted() == null) throw new TelegramIntegrationException("Webhook secret не сгенерирован");
        if (settings.getWebhookUrl() == null) throw new TelegramIntegrationException("Webhook URL не настроен");
    }

    private void register(TelegramBotSettings settings, String secret) {
        String token = cipher.decrypt(settings.getBotTokenEncrypted());
        api.call(token, "setMyCommands", Map.of("commands", commands(settings)));
        api.call(token, "setWebhook", Map.of("url", settings.getWebhookUrl(), "secret_token", secret,
                "allowed_updates", List.of("message", "callback_query")));
    }

    private TelegramBotSettings load() {
        return repository.findById((short) 1).orElseGet(() -> {
            TelegramBotSettings s = new TelegramBotSettings(); s.setCommandsJson(writeCommands(DEFAULT_COMMANDS)); return s;
        });
    }

    private String normalizeWebhookUrl(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            URI uri = URI.create(value.trim());
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null)
                throw new IllegalArgumentException();
            return uri.toString();
        } catch (IllegalArgumentException e) { throw new TelegramIntegrationException("Webhook URL должен быть корректным HTTPS URL"); }
    }

    private String writeCommands(List<TelegramCommandDto> commands) {
        try { return json.writeValueAsString(commands); }
        catch (Exception e) { throw new TelegramIntegrationException("Не удалось сохранить команды Telegram", e); }
    }
    private List<TelegramCommandDto> commands(TelegramBotSettings settings) {
        try { return settings.getCommandsJson() == null ? DEFAULT_COMMANDS : json.readValue(settings.getCommandsJson(), new TypeReference<>() {}); }
        catch (Exception e) { throw new TelegramIntegrationException("Некорректная конфигурация команд Telegram", e); }
    }
    private TelegramSettingsDto dto(TelegramBotSettings s) {
        if (s == null) return new TelegramSettingsDto(false, false, null, false, null, null, DEFAULT_COMMANDS, null, null);
        boolean token = s.getBotTokenEncrypted() != null;
        return new TelegramSettingsDto(s.isEnabled(), token, token ? "••••••••" : null,
                s.getWebhookSecretEncrypted() != null, s.getWebhookUrl(), s.getBotUsername(), commands(s), s.getUpdatedAt(), s.getUpdatedBy());
    }
}

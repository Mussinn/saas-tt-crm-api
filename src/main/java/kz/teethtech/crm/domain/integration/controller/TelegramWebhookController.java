package kz.teethtech.crm.domain.integration.controller;

import kz.teethtech.crm.domain.integration.dto.TelegramUpdateDto;
import kz.teethtech.crm.domain.integration.service.TelegramWebhookService;
import kz.teethtech.crm.domain.integration.service.TelegramRuntimeSettings;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RestController
@RequestMapping("/integrations/telegram")
@RequiredArgsConstructor
public class TelegramWebhookController {
    private final TelegramWebhookService service;
    private final TelegramRuntimeSettings settings;

    @PostMapping("/webhook")
    public ResponseEntity<Void> receive(
            @RequestHeader(value = "X-Telegram-Bot-Api-Secret-Token", required = false) String suppliedSecret,
            @RequestBody TelegramUpdateDto update) {
        if (!validSecret(suppliedSecret)) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        service.receive(update);
        return ResponseEntity.ok().build();
    }

    private boolean validSecret(String suppliedSecret) {
        if (!settings.enabled()) return false;
        String webhookSecret = settings.webhookSecret();
        return webhookSecret != null && !webhookSecret.isBlank() && suppliedSecret != null && MessageDigest.isEqual(
                webhookSecret.getBytes(StandardCharsets.UTF_8),
                suppliedSecret.getBytes(StandardCharsets.UTF_8));
    }
}

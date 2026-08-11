package kz.teethtech.crm.domain.notification.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import kz.teethtech.crm.domain.integration.service.TelegramRuntimeSettings;
import kz.teethtech.crm.domain.notification.dto.NotificationDeliveryPayload;
import kz.teethtech.crm.shared.outbox.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import java.net.URI;
import java.net.http.*;
import java.util.Map;

@Component @RequiredArgsConstructor
public class ExternalNotificationOutboxHandler implements OutboxHandler {
    private final ObjectMapper json;
    private final ObjectProvider<JavaMailSender> mailSender;
    @Value("${app.notifications.email-from:no-reply@teethtech.kz}") private String from;
    private final TelegramRuntimeSettings telegramSettings;

    public boolean supports(String type) {
        return "NOTIFICATION_EMAIL".equals(type) || "NOTIFICATION_TELEGRAM".equals(type);
    }

    public void handle(OutboxEvent event) throws Exception {
        NotificationDeliveryPayload payload = json.readValue(event.getPayload(), NotificationDeliveryPayload.class);
        if ("NOTIFICATION_EMAIL".equals(event.getEventType())) {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from); message.setTo(payload.email()); message.setSubject(payload.title()); message.setText(payload.message());
            JavaMailSender sender = mailSender.getIfAvailable();
            if (sender == null) throw new IllegalStateException("SMTP не настроен");
            sender.send(message);
            return;
        }
        if (!telegramSettings.enabled()) throw new IllegalStateException("Telegram bot отключён");
        String telegramToken = telegramSettings.token();
        if (telegramToken == null || telegramToken.isBlank()) throw new IllegalStateException("Telegram bot token не настроен");
        String body = json.writeValueAsString(Map.of("chat_id", payload.telegramChatId(), "text", payload.title() + "\n\n" + payload.message()));
        HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.telegram.org/bot" + telegramToken + "/sendMessage"))
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();
        HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() / 100 != 2) throw new IllegalStateException("Telegram HTTP " + response.statusCode());
    }
}

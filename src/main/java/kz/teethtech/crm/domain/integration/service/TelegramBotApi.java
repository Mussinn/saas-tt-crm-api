package kz.teethtech.crm.domain.integration.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import kz.teethtech.crm.domain.integration.exception.TelegramIntegrationException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Service @RequiredArgsConstructor
public class TelegramBotApi {
    private final ObjectMapper json;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    public JsonNode call(String token, String method, Object body) {
        if (token == null || token.isBlank()) throw new TelegramIntegrationException("Telegram bot token не настроен");
        try {
            HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("https://api.telegram.org/bot" + token + "/" + method))
                    .header("Content-Type", "application/json").timeout(Duration.ofSeconds(15));
            if (body == null) request.GET();
            else request.POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
            HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
            JsonNode payload = json.readTree(response.body());
            if (response.statusCode() / 100 != 2 || !payload.path("ok").asBoolean(false)) {
                String description = payload.path("description").asText("HTTP " + response.statusCode());
                throw new TelegramIntegrationException("Telegram " + method + ": " + description);
            }
            return payload.path("result");
        } catch (TelegramIntegrationException e) { throw e; }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new TelegramIntegrationException("Telegram API вызов прерван", e); }
        catch (Exception e) { throw new TelegramIntegrationException("Telegram API недоступен: " + e.getMessage(), e); }
    }
}

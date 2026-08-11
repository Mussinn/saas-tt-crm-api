package kz.teethtech.crm.domain.integration.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class TelegramBotClient {
    private final TelegramRuntimeSettings settings;
    private final TelegramBotApi api;

    public void sendText(long chatId, String text) { sendMessage(chatId, text, null); }

    public void requestPhone(long chatId, String text) {
        sendMessage(chatId, text, Map.of(
                "keyboard", List.of(List.of(Map.of("text", "📱 Отправить номер телефона", "request_contact", true))),
                "resize_keyboard", true, "one_time_keyboard", true));
    }

    public void chooseWorkType(long chatId) {
        sendMessage(chatId, "Выберите вид работы:", Map.of("inline_keyboard", List.of(
                List.of(button("Коронка", "work:CROWN"), button("Мост", "work:BRIDGE")),
                List.of(button("Протез", "work:PROSTHESIS"), button("Другое", "work:OTHER")))));
    }

    public void confirm(long chatId, String text) {
        sendMessage(chatId, text, Map.of("inline_keyboard", List.of(List.of(
                button("✅ Отправить", "form:confirm"), button("🔄 Заполнить заново", "form:restart")))));
    }

    public void answerCallback(String callbackId) {
        if (callbackId == null) return;
        call("answerCallbackQuery", Map.of("callback_query_id", callbackId));
    }

    private Map<String, Object> button(String text, String data) { return Map.of("text", text, "callback_data", data); }

    private void sendMessage(long chatId, String text, Object markup) {
        var body = new java.util.LinkedHashMap<String, Object>();
        body.put("chat_id", chatId); body.put("text", text);
        if (markup != null) body.put("reply_markup", markup);
        else body.put("reply_markup", Map.of("remove_keyboard", true));
        call("sendMessage", body);
    }

    private void call(String method, Object body) {
        if (!settings.enabled()) { log.warn("Telegram bot отключён или не настроен"); return; }
        try {
            api.call(settings.token(), method, body);
        } catch (Exception e) { log.warn("Не удалось вызвать Telegram {}: {}", method, e.getMessage()); }
    }
}

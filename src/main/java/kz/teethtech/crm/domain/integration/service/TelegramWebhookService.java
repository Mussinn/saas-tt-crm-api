package kz.teethtech.crm.domain.integration.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import kz.teethtech.crm.domain.integration.dto.IncomingRequestCreateDto;
import kz.teethtech.crm.domain.integration.dto.TelegramConversation;
import kz.teethtech.crm.domain.integration.dto.TelegramUpdateDto;
import kz.teethtech.crm.domain.notification.service.TelegramLinkService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class TelegramWebhookService {
    private static final Duration TTL = Duration.ofHours(24);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.uuuu");
    private static final ZoneId LAB_ZONE = ZoneId.of("Asia/Aqtobe");
    private final IncomingRequestService incomingRequests;
    private final TelegramBotClient bot;
    private final StringRedisTemplate redis;
    private final ObjectMapper json;
    private final TelegramLinkService telegramLinks;

    public void receive(TelegramUpdateDto update) {
        if (update == null || update.updateId() == null || !claim(update.updateId())) return;
        try {
            if (update.callbackQuery() != null) handleCallback(update, update.callbackQuery());
            else if (update.message() != null) handleMessage(update, update.message());
        } catch (RuntimeException e) {
            redis.delete(processedKey(update.updateId()));
            throw e;
        }
    }

    private void handleMessage(TelegramUpdateDto update, TelegramUpdateDto.TelegramMessageDto message) {
        if (message.chat() == null || message.chat().id() == null) return;
        long chatId = message.chat().id();
        String text = clean(message.text());
        if ("/start".equals(command(text))) {
            String linkCode = commandArgument(text);
            if (linkCode != null) {
                if (!"private".equals(message.chat().type())) {
                    bot.sendText(chatId, "Привязка Telegram доступна только в личном чате с ботом."); return;
                }
                if (telegramLinks.complete(linkCode, chatId))
                    bot.sendText(chatId, "✅ Telegram успешно подключён к вашему аккаунту TeethTech CRM.");
                else bot.sendText(chatId, "Ссылка недействительна или истекла. Создайте новую ссылку в CRM.");
                return;
            }
            start(chatId, message.from()); return;
        }
        if ("/cancel".equals(command(text))) {
            redis.delete(conversationKey(chatId)); bot.sendText(chatId, "Анкета отменена. Для новой заявки нажмите /start"); return;
        }
        TelegramConversation state = load(chatId);
        if (state == null) { bot.sendText(chatId, "Для создания заявки нажмите /start"); return; }

        switch (state.step()) {
            case PHONE -> phone(chatId, message, state);
            case CLINIC -> textStep(chatId, text, state, TelegramConversation.Step.CLINIC);
            case DOCTOR -> textStep(chatId, text, state, TelegramConversation.Step.DOCTOR);
            case PATIENT -> textStep(chatId, text, state, TelegramConversation.Step.PATIENT);
            case WORK_TYPE -> textWorkType(chatId, text, state);
            case TOOTH -> textStep(chatId, text, state, TelegramConversation.Step.TOOTH);
            case DEADLINE -> deadline(chatId, text, state);
            case CONFIRM -> bot.confirm(chatId, summary(state));
        }
    }

    private void handleCallback(TelegramUpdateDto update, TelegramUpdateDto.TelegramCallbackQueryDto callback) {
        bot.answerCallback(callback.id());
        if (callback.message() == null || callback.message().chat() == null || callback.message().chat().id() == null) return;
        long chatId = callback.message().chat().id();
        TelegramConversation state = load(chatId);
        if ("form:restart".equals(callback.data())) { start(chatId, callback.from()); return; }
        if (state == null) { bot.sendText(chatId, "Анкета устарела. Нажмите /start"); return; }
        if (callback.data() != null && callback.data().startsWith("work:") && state.step() == TelegramConversation.Step.WORK_TYPE) {
            String work = switch (callback.data()) {
                case "work:CROWN" -> "Коронка"; case "work:BRIDGE" -> "Мост";
                case "work:PROSTHESIS" -> "Протез"; default -> "Другое";
            };
            TelegramConversation next = state.withWorkType(work); save(chatId, next);
            bot.sendText(chatId, "Укажите номер зуба или диапазон, например: 26 или 14–16"); return;
        }
        if ("form:confirm".equals(callback.data()) && state.step() == TelegramConversation.Step.CONFIRM) {
            createRequest(update, chatId, callback.from(), state);
        }
    }

    private void start(long chatId, TelegramUpdateDto.TelegramUserDto sender) {
        TelegramConversation state = new TelegramConversation(TelegramConversation.Step.PHONE,
                Instant.now().toEpochMilli(), displayName(sender), username(sender), null, null, null, null, null, null, null);
        save(chatId, state);
        bot.requestPhone(chatId, "Здравствуйте! Заполним заявку для лаборатории. Нажмите кнопку ниже, чтобы отправить номер телефона.");
    }

    private void phone(long chatId, TelegramUpdateDto.TelegramMessageDto message, TelegramConversation state) {
        var contact = message.contact();
        if (contact == null || contact.phoneNumber() == null || contact.phoneNumber().isBlank()) {
            bot.requestPhone(chatId, "Пожалуйста, отправьте телефон кнопкой ниже."); return;
        }
        if (contact.userId() != null && message.from() != null && !contact.userId().equals(message.from().id())) {
            bot.requestPhone(chatId, "Нужно отправить собственный номер телефона."); return;
        }
        save(chatId, state.withPhone(contact.phoneNumber()));
        bot.sendText(chatId, "Введите название клиники:");
    }

    private void textStep(long chatId, String text, TelegramConversation state, TelegramConversation.Step step) {
        if (text == null || text.isBlank()) { bot.sendText(chatId, "Поле не может быть пустым. Попробуйте ещё раз:"); return; }
        TelegramConversation next;
        String prompt;
        switch (step) {
            case CLINIC -> { next = state.withClinic(text); prompt = "Введите ФИО врача:"; }
            case DOCTOR -> { next = state.withDoctor(text); prompt = "Введите ФИО пациента:"; }
            case PATIENT -> { next = state.withPatient(text); save(chatId, next); bot.chooseWorkType(chatId); return; }
            case TOOTH -> { next = state.withTooth(text); prompt = "Укажите желаемую дату готовности в формате ДД.ММ.ГГГГ:"; }
            default -> throw new IllegalStateException("Некорректный шаг анкеты");
        }
        save(chatId, next); bot.sendText(chatId, prompt);
    }

    private void textWorkType(long chatId, String text, TelegramConversation state) {
        if (text == null || text.isBlank()) { bot.chooseWorkType(chatId); return; }
        TelegramConversation next = state.withWorkType(text); save(chatId, next);
        bot.sendText(chatId, "Укажите номер зуба или диапазон, например: 26 или 14–16");
    }

    private void deadline(long chatId, String text, TelegramConversation state) {
        try {
            LocalDate parsed = LocalDate.parse(text, DATE);
            if (parsed.isBefore(LocalDate.now(LAB_ZONE))) { bot.sendText(chatId, "Дата не может быть в прошлом. Введите ДД.ММ.ГГГГ:"); return; }
            TelegramConversation next = state.withDeadline(text); save(chatId, next); bot.confirm(chatId, summary(next));
        } catch (DateTimeParseException e) { bot.sendText(chatId, "Не удалось распознать дату. Используйте формат ДД.ММ.ГГГГ, например 25.07.2026"); }
    }

    private void createRequest(TelegramUpdateDto update, long chatId, TelegramUpdateDto.TelegramUserDto sender,
                               TelegramConversation state) {
        String work = state.workType() + ", зуб: " + state.tooth();
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("telegramUpdateId", update.updateId()); metadata.put("chatId", chatId);
        metadata.put("formStartedAt", state.startedAt());
        if (sender != null && sender.id() != null) metadata.put("senderId", sender.id());
        IncomingRequestCreateDto request = new IncomingRequestCreateDto("TELEGRAM",
                "form-" + chatId + "-" + state.startedAt(), state.customerName(), state.phone(), state.username(), work,
                state.clinicName(), state.doctorName(), state.patientName(), state.workType(),
                LocalDate.parse(state.deadline(), DATE).atTime(LocalTime.of(18, 0)).atZone(LAB_ZONE),
                ZonedDateTime.now(LAB_ZONE), metadata);
        var created = incomingRequests.createTrusted(request);
        redis.delete(conversationKey(chatId));
        bot.sendText(chatId, "✅ Заявка принята и передана диспетчеру. Номер заявки: " + created.id());
    }

    private String summary(TelegramConversation s) {
        return "Проверьте заявку:\n\nТелефон: " + s.phone() + "\nКлиника: " + s.clinicName()
                + "\nВрач: " + s.doctorName() + "\nПациент: " + s.patientName() + "\nРабота: " + s.workType()
                + "\nЗуб: " + s.tooth() + "\nСрок: " + s.deadline();
    }

    private boolean claim(long updateId) {
        return Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(processedKey(updateId), "1", TTL));
    }
    private TelegramConversation load(long chatId) {
        String value = redis.opsForValue().get(conversationKey(chatId));
        if (value == null) return null;
        try { return json.readValue(value, TelegramConversation.class); }
        catch (Exception e) { redis.delete(conversationKey(chatId)); return null; }
    }
    private void save(long chatId, TelegramConversation state) {
        try { redis.opsForValue().set(conversationKey(chatId), json.writeValueAsString(state), TTL); }
        catch (Exception e) { throw new IllegalStateException("Не удалось сохранить Telegram-анкету", e); }
    }
    private String conversationKey(long chatId) { return "telegram:conversation:" + chatId; }
    private String processedKey(long updateId) { return "telegram:processed:" + updateId; }
    private String command(String text) {
        if (text == null) return null;
        String value = text.split("\\s+", 2)[0].toLowerCase();
        int botSuffix = value.indexOf('@');
        return botSuffix < 0 ? value : value.substring(0, botSuffix);
    }
    private String commandArgument(String text) {
        if (text == null) return null;
        String[] parts = text.trim().split("\\s+", 2);
        return parts.length == 2 && !parts[1].isBlank() ? parts[1].trim() : null;
    }
    private String clean(String text) { return text == null ? null : text.trim(); }
    private String displayName(TelegramUpdateDto.TelegramUserDto s) {
        if (s == null) return null; return ((s.firstName() == null ? "" : s.firstName()) + " " + (s.lastName() == null ? "" : s.lastName())).trim();
    }
    private String username(TelegramUpdateDto.TelegramUserDto s) {
        if (s == null || s.username() == null || s.username().isBlank()) return null; return "@" + s.username().replaceFirst("^@", "");
    }
}

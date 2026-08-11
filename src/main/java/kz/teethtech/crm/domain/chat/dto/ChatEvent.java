package kz.teethtech.crm.domain.chat.dto;

import java.time.ZonedDateTime;
import java.util.UUID;

public record ChatEvent(String type, UUID conversationId, ChatMessageDto message,
                        UUID userId, ZonedDateTime occurredAt) {
    public static ChatEvent message(ChatMessageDto message) {
        return new ChatEvent("MESSAGE_CREATED", message.conversationId(), message, null, ZonedDateTime.now());
    }
    public static ChatEvent read(UUID conversationId, UUID userId) {
        return new ChatEvent("MESSAGES_READ", conversationId, null, userId, ZonedDateTime.now());
    }
    public static ChatEvent updated(UUID conversationId, UUID affectedUserId) {
        return new ChatEvent("CHAT_UPDATED", conversationId, null, affectedUserId, ZonedDateTime.now());
    }
}

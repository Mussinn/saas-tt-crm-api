package kz.teethtech.crm.domain.chat.dto;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

public record ChatMessageDto(
        UUID id, UUID conversationId, UUID senderId, String senderName,
        String text, UUID replyToId, ZonedDateTime createdAt,
        ZonedDateTime editedAt, boolean deleted, List<ChatAttachmentDto> attachments
) {}

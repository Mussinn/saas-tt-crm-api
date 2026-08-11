package kz.teethtech.crm.domain.chat.dto;

import kz.teethtech.crm.domain.chat.entity.ConversationType;
import java.time.ZonedDateTime;
import java.util.UUID;

public record ChatSummaryDto(
        UUID id, ConversationType type, String title, String lastMessage,
        ZonedDateTime lastMessageAt, long unreadCount
) {}

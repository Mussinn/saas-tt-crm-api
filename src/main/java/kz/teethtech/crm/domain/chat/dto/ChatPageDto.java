package kz.teethtech.crm.domain.chat.dto;

import java.time.ZonedDateTime;
import java.util.List;

public record ChatPageDto(List<ChatMessageDto> content, boolean hasMore, ZonedDateTime nextBefore) {}

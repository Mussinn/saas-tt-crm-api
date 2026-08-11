package kz.teethtech.crm.domain.chat.dto;

import jakarta.validation.constraints.Size;
import java.util.UUID;

public record SendMessageRequest(@Size(max = 4000) String text, UUID replyToId) {}

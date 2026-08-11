package kz.teethtech.crm.domain.chat.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateDirectChatRequest(@NotNull UUID userId) {}

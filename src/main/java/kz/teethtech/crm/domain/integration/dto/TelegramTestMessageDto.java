package kz.teethtech.crm.domain.integration.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TelegramTestMessageDto(@NotNull Long chatId, @Size(max = 1000) String text) {}


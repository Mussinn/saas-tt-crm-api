package kz.teethtech.crm.domain.integration.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record TelegramSettingsUpdateDto(
        boolean enabled,
        @Size(max = 500) String webhookUrl,
        @NotNull @Size(max = 100) List<@Valid TelegramCommandDto> commands) {}


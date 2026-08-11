package kz.teethtech.crm.domain.integration.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TelegramTokenUpdateDto(@NotBlank @Size(max = 200) String token) {}


package kz.teethtech.crm.domain.integration.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TelegramCommandDto(
        @NotBlank @Pattern(regexp = "[a-z0-9_]{1,32}") String command,
        @NotBlank @Size(max = 256) String description) {}


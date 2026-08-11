package kz.teethtech.crm.domain.integration.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.ZonedDateTime;

public record IntegrationApiKeyCreateDto(@NotBlank String sourceCode,
                                         @NotBlank @Size(max = 100) String name,
                                         ZonedDateTime expiresAt) {}

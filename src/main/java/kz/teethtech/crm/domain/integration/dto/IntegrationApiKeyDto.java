package kz.teethtech.crm.domain.integration.dto;

import java.time.ZonedDateTime;
import java.util.UUID;

public record IntegrationApiKeyDto(UUID id, String sourceCode, String name, String keyPrefix,
                                   boolean active, ZonedDateTime expiresAt, ZonedDateTime lastUsedAt,
                                   ZonedDateTime createdAt, ZonedDateTime revokedAt) {}

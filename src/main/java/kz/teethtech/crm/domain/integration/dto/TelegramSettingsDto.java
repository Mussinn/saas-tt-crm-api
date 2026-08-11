package kz.teethtech.crm.domain.integration.dto;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

public record TelegramSettingsDto(boolean enabled, boolean tokenConfigured, String tokenMask,
                                  boolean webhookSecretConfigured, String webhookUrl, String botUsername,
                                  List<TelegramCommandDto> commands, ZonedDateTime updatedAt, UUID updatedBy) {}


package kz.teethtech.crm.domain.notification.dto;

import java.time.Instant;

public record TelegramLinkDto(String url, Instant expiresAt) {}


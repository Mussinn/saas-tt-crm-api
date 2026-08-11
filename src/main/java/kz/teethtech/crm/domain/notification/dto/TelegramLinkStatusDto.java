package kz.teethtech.crm.domain.notification.dto;

public record TelegramLinkStatusDto(boolean connected, boolean enabled, String chatIdMask) {}


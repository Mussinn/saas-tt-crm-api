package kz.teethtech.crm.domain.notification.dto;
public record NotificationDeliveryPayload(String email,String telegramChatId,String title,String message){}

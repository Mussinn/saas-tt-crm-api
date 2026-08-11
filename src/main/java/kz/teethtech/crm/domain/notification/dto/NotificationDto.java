package kz.teethtech.crm.domain.notification.dto;import java.time.ZonedDateTime;import java.util.UUID;
public record NotificationDto(UUID id,String type,String title,String message,String resourceType,UUID resourceId,ZonedDateTime readAt,ZonedDateTime createdAt){}

package kz.teethtech.crm.domain.notification.dto;
public record NotificationPreferenceDto(boolean inAppEnabled,boolean emailEnabled,boolean telegramEnabled,String telegramChatId,boolean taskAssigned,boolean deadlineWarning,boolean taskOverdue,boolean qualityIncident,boolean stockWarning){}

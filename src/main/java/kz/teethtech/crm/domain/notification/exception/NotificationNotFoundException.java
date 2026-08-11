package kz.teethtech.crm.domain.notification.exception;import kz.teethtech.crm.shared.exception.DomainNotFoundException;import java.util.UUID;
public class NotificationNotFoundException extends DomainNotFoundException{public NotificationNotFoundException(UUID id){super("Уведомление не найдено: "+id);}}

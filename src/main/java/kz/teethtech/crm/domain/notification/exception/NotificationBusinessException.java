package kz.teethtech.crm.domain.notification.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class NotificationBusinessException extends DomainBusinessException {
    public NotificationBusinessException(String message) { super(message); }
}


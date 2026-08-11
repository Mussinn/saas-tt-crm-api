package kz.teethtech.crm.domain.integration.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class TelegramIntegrationException extends DomainBusinessException {
    public TelegramIntegrationException(String message) { super(message); }
    public TelegramIntegrationException(String message, Throwable cause) { super(message, cause); }
}


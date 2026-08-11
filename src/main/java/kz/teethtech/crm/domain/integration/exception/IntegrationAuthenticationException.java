package kz.teethtech.crm.domain.integration.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class IntegrationAuthenticationException extends DomainBusinessException {
    public IntegrationAuthenticationException() {
        super("Неверный, отозванный или истёкший ключ интеграции");
    }
}

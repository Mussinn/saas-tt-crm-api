package kz.teethtech.crm.domain.identity.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class AccountUnavailableException extends DomainBusinessException {
    public AccountUnavailableException(String message) {
        super(message);
    }
}

package kz.teethtech.crm.domain.identity.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class InvalidPasswordException extends DomainBusinessException {
    public InvalidPasswordException() {
        super("Не правильный пароль");
    }
}

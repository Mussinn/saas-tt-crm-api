package kz.teethtech.crm.domain.identity.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class InvalidRefreshSessionException extends DomainBusinessException {
    public InvalidRefreshSessionException() { super("Refresh-сессия недействительна или истекла"); }
}

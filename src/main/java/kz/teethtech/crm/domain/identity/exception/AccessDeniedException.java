package kz.teethtech.crm.domain.identity.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class AccessDeniedException extends DomainBusinessException {
    public AccessDeniedException(String message) {
        super(message);
    }
}

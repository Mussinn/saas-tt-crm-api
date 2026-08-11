package kz.teethtech.crm.domain.identity.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class RoleBusinessException extends DomainBusinessException {
    public RoleBusinessException(String message) {
        super(message);
    }
}

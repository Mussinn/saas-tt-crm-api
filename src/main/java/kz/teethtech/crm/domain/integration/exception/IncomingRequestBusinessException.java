package kz.teethtech.crm.domain.integration.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class IncomingRequestBusinessException extends DomainBusinessException {
    public IncomingRequestBusinessException(String message) { super(message); }
}

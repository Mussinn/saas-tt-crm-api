package kz.teethtech.crm.domain.storage.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class MinioOperationException extends DomainBusinessException {
    public MinioOperationException(String message, Throwable cause) {
        super(message, cause);
    }
}
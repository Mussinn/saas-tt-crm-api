package kz.teethtech.crm.domain.documents.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class DocumentException extends DomainBusinessException {
    public DocumentException(String message) {
        super(message);
    }
}

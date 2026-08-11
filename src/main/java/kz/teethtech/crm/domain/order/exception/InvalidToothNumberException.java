package kz.teethtech.crm.domain.order.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class InvalidToothNumberException extends DomainBusinessException {
    public InvalidToothNumberException(int toothNumber) {
        super("Некорректный номер зуба: " + toothNumber);
    }
}

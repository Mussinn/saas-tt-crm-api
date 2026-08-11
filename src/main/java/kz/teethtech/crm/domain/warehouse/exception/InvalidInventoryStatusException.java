package kz.teethtech.crm.domain.warehouse.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class InvalidInventoryStatusException extends DomainBusinessException {
    public InvalidInventoryStatusException(String current, String expected) {
        super(String.format("Некорректный статус инвентаризации: текущий [%s], ожидался [%s]", current, expected));
    }
}

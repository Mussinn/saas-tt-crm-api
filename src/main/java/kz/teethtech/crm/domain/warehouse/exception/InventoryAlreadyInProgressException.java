package kz.teethtech.crm.domain.warehouse.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class InventoryAlreadyInProgressException extends DomainBusinessException {
    public InventoryAlreadyInProgressException() {
        super("Уже есть активная инвентаризация. Завершите её перед началом новой.");
    }
}
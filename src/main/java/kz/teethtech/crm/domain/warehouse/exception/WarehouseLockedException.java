package kz.teethtech.crm.domain.warehouse.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class WarehouseLockedException extends DomainBusinessException {
    public WarehouseLockedException() {
        super("Склад заблокирован: идёт инвентаризация. Дождитесь её завершения.");
    }
}
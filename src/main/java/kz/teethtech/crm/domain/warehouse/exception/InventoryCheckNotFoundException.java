package kz.teethtech.crm.domain.warehouse.exception;

import kz.teethtech.crm.shared.exception.DomainNotFoundException;
import java.util.UUID;

public class InventoryCheckNotFoundException extends DomainNotFoundException {
    public InventoryCheckNotFoundException(UUID id) {
        super("Инвентаризация с ID [" + id + "] не найдена");
    }
}
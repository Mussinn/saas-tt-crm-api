package kz.teethtech.crm.domain.warehouse.exception;

import kz.teethtech.crm.shared.exception.DomainNotFoundException;
import java.util.UUID;

public class NomenclatureNotFoundException extends DomainNotFoundException {
    public NomenclatureNotFoundException(UUID id) {
        super("Номенклатура с ID [" + id + "] не найдена");
    }
}
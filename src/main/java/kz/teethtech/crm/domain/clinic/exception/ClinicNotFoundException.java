// Клиника не найдена
package kz.teethtech.crm.domain.clinic.exception;

import kz.teethtech.crm.shared.exception.DomainNotFoundException;
import java.util.UUID;

public class ClinicNotFoundException extends DomainNotFoundException {
    public ClinicNotFoundException(UUID id) {
        super("Клиника с ID " + id + " не найдена");
    }
}
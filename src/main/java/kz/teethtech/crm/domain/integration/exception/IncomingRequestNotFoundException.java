package kz.teethtech.crm.domain.integration.exception;

import kz.teethtech.crm.shared.exception.DomainNotFoundException;
import java.util.UUID;

public class IncomingRequestNotFoundException extends DomainNotFoundException {
    public IncomingRequestNotFoundException(UUID id) { super("Входящая заявка не найдена: " + id); }
}

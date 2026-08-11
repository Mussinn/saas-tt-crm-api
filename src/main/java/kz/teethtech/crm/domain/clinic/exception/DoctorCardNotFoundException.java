package kz.teethtech.crm.domain.clinic.exception;

import kz.teethtech.crm.shared.exception.DomainNotFoundException;
import java.util.UUID;

public class DoctorCardNotFoundException extends DomainNotFoundException {
    public DoctorCardNotFoundException(UUID id) {
        super("Карточка доктора с ID " + id + " не найдена");
    }

    public DoctorCardNotFoundException(String name) {
        super("Карточка доктора с именем " + name + " не найдена");
    }
}

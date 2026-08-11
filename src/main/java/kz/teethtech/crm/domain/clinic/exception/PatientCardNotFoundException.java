package kz.teethtech.crm.domain.clinic.exception;

import kz.teethtech.crm.shared.exception.DomainNotFoundException;
import java.util.UUID;

public class PatientCardNotFoundException extends DomainNotFoundException {
    public PatientCardNotFoundException(UUID id) {
        super("Карточка пациента с ID " + id + " не найдена");
    }

    public PatientCardNotFoundException(String name) {
        super("Карточка пациента с именем " + name + " не найдена");
    }
}
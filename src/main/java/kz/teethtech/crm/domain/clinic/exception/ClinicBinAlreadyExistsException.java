package kz.teethtech.crm.domain.clinic.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class ClinicBinAlreadyExistsException extends DomainBusinessException {
    public ClinicBinAlreadyExistsException(String bin) {
        super("Клиника с БИН " + bin + " уже зарегистрирована в Казахстане");
    }
}
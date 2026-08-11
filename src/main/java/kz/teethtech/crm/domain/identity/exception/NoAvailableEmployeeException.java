package kz.teethtech.crm.domain.identity.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class NoAvailableEmployeeException extends DomainBusinessException {
    public NoAvailableEmployeeException(String roleCode) {
        super("Нет доступных специалистов с ролью: " + roleCode);
    }
}

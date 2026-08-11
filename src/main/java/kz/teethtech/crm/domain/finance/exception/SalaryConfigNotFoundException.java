package kz.teethtech.crm.domain.finance.exception;

import kz.teethtech.crm.shared.exception.DomainNotFoundException;
import java.util.UUID;

public class SalaryConfigNotFoundException extends DomainNotFoundException {
    public SalaryConfigNotFoundException(UUID userId) {
        super("Настройки зарплаты не найдены для пользователя: " + userId);
    }
}

package kz.teethtech.crm.domain.finance.exception;

import kz.teethtech.crm.shared.exception.DomainNotFoundException;

import java.util.UUID;

public class SalaryPlanNotFoundException extends DomainNotFoundException {
    public SalaryPlanNotFoundException(UUID userId) {
        super("План зарплаты не найден для сотрудника: " + userId);
    }
}

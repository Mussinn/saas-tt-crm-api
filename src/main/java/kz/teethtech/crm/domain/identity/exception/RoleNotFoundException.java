package kz.teethtech.crm.domain.identity.exception;

import kz.teethtech.crm.shared.exception.DomainNotFoundException;

public class RoleNotFoundException extends DomainNotFoundException {
    public RoleNotFoundException(String role) {
        super("Роль " + role + " не найдена");
    }
}

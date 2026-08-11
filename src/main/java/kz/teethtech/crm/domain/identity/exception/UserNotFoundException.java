// Пользователь (сотрудник) не найден
package kz.teethtech.crm.domain.identity.exception;

import kz.teethtech.crm.shared.exception.DomainNotFoundException;
import java.util.UUID;

public class UserNotFoundException extends DomainNotFoundException {
    public UserNotFoundException(UUID id) {
        super("Сотрудник с ID " + id + " не найден");
    }
    public UserNotFoundException(String email) {
        super("Сотрудник с email " + email + " не найден");
    }
}
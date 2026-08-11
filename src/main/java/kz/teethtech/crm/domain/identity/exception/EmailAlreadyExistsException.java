// Занят email при регистрации техника/админа
package kz.teethtech.crm.domain.identity.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class EmailAlreadyExistsException extends DomainBusinessException {
    public EmailAlreadyExistsException(String email) {
        super("Пользователь с email " + email + " уже существует в системе");
    }
}
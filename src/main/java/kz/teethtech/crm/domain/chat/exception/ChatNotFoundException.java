package kz.teethtech.crm.domain.chat.exception;

import kz.teethtech.crm.shared.exception.DomainNotFoundException;
import java.util.UUID;

public class ChatNotFoundException extends DomainNotFoundException {
    public ChatNotFoundException(UUID id) { super("Чат с ID [" + id + "] не найден"); }
}

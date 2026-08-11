package kz.teethtech.crm.domain.chat.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class InvalidChatRequestException extends DomainBusinessException {
    public InvalidChatRequestException(String message) { super(message); }
}

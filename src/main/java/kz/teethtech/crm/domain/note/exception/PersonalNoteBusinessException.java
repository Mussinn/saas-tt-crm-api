package kz.teethtech.crm.domain.note.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class PersonalNoteBusinessException extends DomainBusinessException {
    public PersonalNoteBusinessException(String message) {
        super(message);
    }
}

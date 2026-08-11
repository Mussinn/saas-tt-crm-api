package kz.teethtech.crm.domain.note.exception;

import kz.teethtech.crm.shared.exception.DomainNotFoundException;

import java.util.UUID;

public class PersonalNoteNotFoundException extends DomainNotFoundException {
    public PersonalNoteNotFoundException(UUID id) {
        super("Личная заметка с ID " + id + " не найдена");
    }
}

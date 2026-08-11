package kz.teethtech.crm.domain.dictionary.exception;

import kz.teethtech.crm.shared.exception.DomainNotFoundException;

import java.util.UUID;

public class DictionaryEntityAlreadyExistsException extends DomainNotFoundException {
    public DictionaryEntityAlreadyExistsException(String dictionaryName, UUID id) {
        super("В справочнике [" + dictionaryName + "] уже есть запись с ID: " + id);
    }

    public DictionaryEntityAlreadyExistsException(String dictionaryName, String code) {
        super("В справочнике [" + dictionaryName + "] уже есть запись: " + code);
    }
}

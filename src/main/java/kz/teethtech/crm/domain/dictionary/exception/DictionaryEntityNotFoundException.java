// Элемент справочника (Цвет, Материал) не найден
package kz.teethtech.crm.domain.dictionary.exception;

import kz.teethtech.crm.shared.exception.DomainNotFoundException;
import java.util.UUID;

public class DictionaryEntityNotFoundException extends DomainNotFoundException {
    public DictionaryEntityNotFoundException(String dictionaryName, UUID id) {
        super("В справочнике [" + dictionaryName + "] не найдена запись с ID: " + id);
    }
}
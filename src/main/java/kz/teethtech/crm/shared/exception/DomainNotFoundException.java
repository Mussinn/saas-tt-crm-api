package kz.teethtech.crm.shared.exception;

// Базовое исключение для ситуаций, когда что-то не найдено (404 Not Found)
public abstract class DomainNotFoundException extends RuntimeException {
    protected DomainNotFoundException(String message) {
        super(message);
    }
}
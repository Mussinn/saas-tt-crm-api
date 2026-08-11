package kz.teethtech.crm.shared.exception;

// Базовое исключение для нарушения бизнес-правил (400 Bad Request)
// Например: "Нельзя редактировать готовый заказ"
public abstract class DomainBusinessException extends RuntimeException {
    protected DomainBusinessException(String message) {
        super(message);
    }
    protected DomainBusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}
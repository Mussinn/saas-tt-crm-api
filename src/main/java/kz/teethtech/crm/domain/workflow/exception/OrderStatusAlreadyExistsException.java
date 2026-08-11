package kz.teethtech.crm.domain.workflow.exception;

public class OrderStatusAlreadyExistsException extends RuntimeException {
    public OrderStatusAlreadyExistsException(String message) {
        super(message);
    }
}

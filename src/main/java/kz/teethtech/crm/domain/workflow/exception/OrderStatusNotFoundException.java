package kz.teethtech.crm.domain.workflow.exception;

import kz.teethtech.crm.shared.exception.DomainNotFoundException;
import java.util.UUID;

public class OrderStatusNotFoundException extends DomainNotFoundException {
    public OrderStatusNotFoundException(UUID id) {
        super("Статус заказа с ID " + id + " не найден");
    }
    public OrderStatusNotFoundException(String orderNumber) {
        super("Статус заказа № " + orderNumber + " не найден");
    }
}
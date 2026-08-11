package kz.teethtech.crm.domain.order.exception;

import kz.teethtech.crm.shared.exception.DomainNotFoundException;
import java.util.UUID;

public class OrderNotFoundException extends DomainNotFoundException {
    public OrderNotFoundException(UUID id) {
        super("Заказ с ID " + id + " не найден");
    }
    public OrderNotFoundException(String orderNumber) {
        super("Заказ № " + orderNumber + " не найден");
    }
}
package kz.teethtech.crm.domain.order.exception;

import kz.teethtech.crm.shared.exception.DomainNotFoundException;

import java.util.UUID;

public class OrderTaskNotFoundException extends DomainNotFoundException {
    public OrderTaskNotFoundException(UUID id) {
        super("Задача заказа с ID " + id + " не найден");
    }
}

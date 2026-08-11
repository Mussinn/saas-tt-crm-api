// Заказ уже ушел в работу, его нельзя удалить
package kz.teethtech.crm.domain.order.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class OrderCannotBeDeletedException extends DomainBusinessException {
    public OrderCannotBeDeletedException(String orderNumber, String currentStatus) {
        super("Заказ № " + orderNumber + " нельзя удалить, так как он уже находится на этапе: " + currentStatus);
    }
}
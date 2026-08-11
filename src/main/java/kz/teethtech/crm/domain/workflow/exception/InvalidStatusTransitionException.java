// Попытка сломать Канбан-логику (например, прыгнуть из "Новый" сразу в "Готово", минуя "Моделирование")
package kz.teethtech.crm.domain.workflow.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class InvalidStatusTransitionException extends DomainBusinessException {
    public InvalidStatusTransitionException(String fromStatus, String toStatus) {
        super("Невозможный переход по Канбану: нельзя перевести заказ из статуса [" + fromStatus + "] в статус [" + toStatus + "]");
    }
    public InvalidStatusTransitionException(String string) {
        super("Невозможный переход по Канбану: нельзя перевести заказ: [" + string + "] ");
    }
}
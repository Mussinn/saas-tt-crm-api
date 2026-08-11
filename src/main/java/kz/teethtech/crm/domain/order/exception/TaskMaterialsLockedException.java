package kz.teethtech.crm.domain.order.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class TaskMaterialsLockedException extends DomainBusinessException {
    public TaskMaterialsLockedException() {
        super("Нельзя менять материалы после начала поэтапного учёта расхода");
    }
}

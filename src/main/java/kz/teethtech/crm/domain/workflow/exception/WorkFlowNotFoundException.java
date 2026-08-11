package kz.teethtech.crm.domain.workflow.exception;

import kz.teethtech.crm.shared.exception.DomainNotFoundException;

import java.util.UUID;

public class WorkFlowNotFoundException extends DomainNotFoundException {
    public WorkFlowNotFoundException(UUID id) {
        super("Перемещение с ID " + id + " не найден");
    }
    public WorkFlowNotFoundException(String workFlowNumber) {
        super("Перемещение № " + workFlowNumber + " не найден");
    }
}

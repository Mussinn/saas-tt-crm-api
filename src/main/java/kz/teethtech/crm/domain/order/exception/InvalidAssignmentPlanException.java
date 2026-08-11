package kz.teethtech.crm.domain.order.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class InvalidAssignmentPlanException extends DomainBusinessException {

    public InvalidAssignmentPlanException(String message) {
        super(message);
    }
}

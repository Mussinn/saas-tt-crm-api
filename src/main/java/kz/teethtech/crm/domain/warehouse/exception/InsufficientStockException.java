package kz.teethtech.crm.domain.warehouse.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;
import java.math.BigDecimal;

public class InsufficientStockException extends DomainBusinessException {
    public InsufficientStockException(String nomenclatureName, BigDecimal available, BigDecimal requested) {
        super(String.format("Недостаточно остатка по позиции [%s]: доступно %s, запрошено %s",
                nomenclatureName, available, requested));
    }
}
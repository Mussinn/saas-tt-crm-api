package kz.teethtech.crm.domain.warehouse.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

public class StockOperationLockTimeoutException extends DomainBusinessException {
  public StockOperationLockTimeoutException(String nomenclatureName) {
    super("Позиция [" + nomenclatureName + "] сейчас обрабатывается другой операцией. Повторите чуть позже.");
  }
}
package kz.teethtech.crm.domain.warehouse.aspect;

import kz.teethtech.crm.domain.warehouse.exception.WarehouseLockedException;
import kz.teethtech.crm.domain.warehouse.service.WarehouseLockStatusService;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * @Order(1) — должен выполниться раньше @Transactional advice (которое по умолчанию
 * на более низком приоритете), чтобы не открывать транзакцию впустую при заблокированном складе.
 */
@Aspect
@Component
@Order(1)
@RequiredArgsConstructor
public class WarehouseLockAspect {

    private final WarehouseLockStatusService lockStatusService;

    @Before("@annotation(kz.teethtech.crm.domain.warehouse.annotation.RequiresWarehouseUnlocked)")
    public void checkWarehouseUnlocked() {
        if (lockStatusService.isLocked()) {
            throw new WarehouseLockedException();
        }
    }
}
package kz.teethtech.crm.domain.warehouse.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import kz.teethtech.crm.domain.warehouse.exception.WarehouseLockedException;
import kz.teethtech.crm.domain.warehouse.repository.InventoryCheckRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WarehouseLockStatusService {

    private final InventoryCheckRepository inventoryCheckRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Cacheable(cacheManager = "warehouseCacheManager", value = "warehouseLockStatus", key = "'isLocked'")
    public boolean isLocked() {
        return inventoryCheckRepository.existsByStatusLocksWarehouseTrue();
    }

    /**
     * Сериализует запуск инвентаризации и все операции, меняющие доступный остаток.
     * Метод должен вызываться внутри транзакции. Проверка выполняется напрямую в БД,
     * без кэша, поэтому конкурентная операция не проскочит между check и commit.
     */
    public void lockAndAssertUnlocked() {
        entityManager.createNativeQuery("select pg_advisory_xact_lock(846321)").getSingleResult();
        if (inventoryCheckRepository.existsByStatusLocksWarehouseTrue()) {
            throw new WarehouseLockedException();
        }
    }

    /** Блокирует общий складской контур перед переводом инвентаризации в активную фазу. */
    public void lockForInventoryStart() {
        entityManager.createNativeQuery("select pg_advisory_xact_lock(846321)").getSingleResult();
    }
}

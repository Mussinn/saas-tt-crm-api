package kz.teethtech.crm.domain.warehouse.repository;
import kz.teethtech.crm.domain.warehouse.entity.InventoryStatusRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface InventoryStatusRuleRepository extends JpaRepository<InventoryStatusRule,String> {
 Optional<InventoryStatusRule> findByInitialTrueAndActiveTrue();
 Optional<InventoryStatusRule> findByLocksWarehouseTrueAndActiveTrue();
 Optional<InventoryStatusRule> findByMarksCompletedTrueAndActiveTrue();
 Optional<InventoryStatusRule> findByMarksCancelledTrueAndActiveTrue();
 Optional<InventoryStatusRule> findByInitialTrue();
 Optional<InventoryStatusRule> findByLocksWarehouseTrue();
 Optional<InventoryStatusRule> findByMarksCompletedTrue();
 Optional<InventoryStatusRule> findByMarksCancelledTrue();
 List<InventoryStatusRule> findAllByOrderByCodeAsc();
}

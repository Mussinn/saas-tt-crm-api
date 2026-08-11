package kz.teethtech.crm.domain.warehouse.repository;
import kz.teethtech.crm.domain.warehouse.entity.StockMovementTypeRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface StockMovementTypeRuleRepository extends JpaRepository<StockMovementTypeRule,String> {
 Optional<StockMovementTypeRule> findByIncreasesStockTrueAndActiveTrue();
 Optional<StockMovementTypeRule> findByDecreasesStockTrueAndActiveTrue();
 Optional<StockMovementTypeRule> findByInventoryAdjustmentTrueAndActiveTrue();
 Optional<StockMovementTypeRule> findByIncreasesStockTrue();
 Optional<StockMovementTypeRule> findByDecreasesStockTrue();
 Optional<StockMovementTypeRule> findByInventoryAdjustmentTrue();
 List<StockMovementTypeRule> findAllByOrderByCodeAsc();
}

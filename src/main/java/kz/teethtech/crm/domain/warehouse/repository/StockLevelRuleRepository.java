package kz.teethtech.crm.domain.warehouse.repository;
import kz.teethtech.crm.domain.warehouse.entity.StockLevelRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface StockLevelRuleRepository extends JpaRepository<StockLevelRule,String> {
 List<StockLevelRule> findAllByActiveTrueOrderBySortOrderAsc();
 List<StockLevelRule> findAllByOrderBySortOrderAsc();
}

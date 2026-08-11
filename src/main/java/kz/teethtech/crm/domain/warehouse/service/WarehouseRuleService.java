package kz.teethtech.crm.domain.warehouse.service;

import kz.teethtech.crm.domain.warehouse.dto.*;
import kz.teethtech.crm.domain.warehouse.entity.*;
import kz.teethtech.crm.domain.warehouse.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service @RequiredArgsConstructor
public class WarehouseRuleService {
 private final InventoryStatusRuleRepository statuses;
 private final StockMovementTypeRuleRepository movements;
 private final StockLevelRuleRepository levels;

 @Transactional(readOnly=true) public List<InventoryStatusRuleDto> getStatuses(){return statuses.findAllByOrderByCodeAsc().stream().map(this::dto).toList();}
 @CacheEvict(cacheManager="warehouseCacheManager", value="warehouseLockStatus", allEntries=true)
 @Transactional public InventoryStatusRuleDto saveStatus(InventoryStatusRuleDto d){
  String c=code(d.code()); InventoryStatusRule r=statuses.findById(c).orElseGet(InventoryStatusRule::new);
  if((d.initial()||d.locksWarehouse()||d.marksCompleted()||d.marksCancelled())&&!d.active()) throw new IllegalArgumentException("Системный статус должен быть активным");
  clear(d.initial(),statuses.findByInitialTrue(),c,x->x.setInitial(false));
  clear(d.locksWarehouse(),statuses.findByLocksWarehouseTrue(),c,x->x.setLocksWarehouse(false));
  clear(d.marksCompleted(),statuses.findByMarksCompletedTrue(),c,x->x.setMarksCompleted(false));
  clear(d.marksCancelled(),statuses.findByMarksCancelledTrue(),c,x->x.setMarksCancelled(false)); statuses.flush();
  r.setCode(c);r.setName(d.name());r.setInitial(d.initial());r.setLocksWarehouse(d.locksWarehouse());r.setAllowsCounting(d.allowsCounting());r.setMarksCompleted(d.marksCompleted());r.setMarksCancelled(d.marksCancelled());r.setTerminal(d.terminal());r.setActive(d.active());
  if(r.isInitial()&&r.isTerminal())throw new IllegalArgumentException("Начальный статус не может быть терминальным");
  return dto(statuses.save(r));
 }
 @Transactional(readOnly=true) public List<StockMovementTypeRuleDto> getMovements(){return movements.findAllByOrderByCodeAsc().stream().map(this::dto).toList();}
 @Transactional public StockMovementTypeRuleDto saveMovement(StockMovementTypeRuleDto d){
  String c=code(d.code());int flags=(d.increasesStock()?1:0)+(d.decreasesStock()?1:0)+(d.inventoryAdjustment()?1:0);if(flags!=1)throw new IllegalArgumentException("Тип движения должен иметь ровно одно назначение");if(!d.active())throw new IllegalArgumentException("Системный тип движения должен быть активным");
  clear(d.increasesStock(),movements.findByIncreasesStockTrue(),c,x->x.setIncreasesStock(false));clear(d.decreasesStock(),movements.findByDecreasesStockTrue(),c,x->x.setDecreasesStock(false));clear(d.inventoryAdjustment(),movements.findByInventoryAdjustmentTrue(),c,x->x.setInventoryAdjustment(false));movements.flush();
  StockMovementTypeRule r=movements.findById(c).orElseGet(StockMovementTypeRule::new);r.setCode(c);r.setName(d.name());r.setIncreasesStock(d.increasesStock());r.setDecreasesStock(d.decreasesStock());r.setInventoryAdjustment(d.inventoryAdjustment());r.setActive(d.active());return dto(movements.save(r));
 }
 @Transactional(readOnly=true) public List<StockLevelRuleDto> getLevels(){return levels.findAllByOrderBySortOrderAsc().stream().map(this::dto).toList();}
 @Transactional public StockLevelRuleDto saveLevel(StockLevelRuleDto d){String c=code(d.code());if(d.minRatio().signum()<0||d.maxRatio()!=null&&d.maxRatio().compareTo(d.minRatio())<=0)throw new IllegalArgumentException("Некорректный диапазон коэффициентов");StockLevelRule r=levels.findById(c).orElseGet(StockLevelRule::new);r.setCode(c);r.setName(d.name());r.setMinRatio(d.minRatio());r.setMaxRatio(d.maxRatio());r.setCountsAsLow(d.countsAsLow());r.setColorHex(d.colorHex());r.setSortOrder(d.sortOrder());r.setActive(d.active());StockLevelRule saved=levels.save(r);validateRanges();return dto(saved);}
 private void validateRanges(){List<StockLevelRule> a=levels.findAllByActiveTrueOrderBySortOrderAsc();if(a.isEmpty()||a.get(0).getMinRatio().signum()!=0||a.get(a.size()-1).getMaxRatio()!=null)throw new IllegalArgumentException("Активные диапазоны должны покрывать значения от 0 без верхнего ограничения");for(int i=1;i<a.size();i++)if(a.get(i-1).getMaxRatio()==null||a.get(i-1).getMaxRatio().compareTo(a.get(i).getMinRatio())!=0)throw new IllegalArgumentException("Активные диапазоны остатков должны идти непрерывно без пересечений");}
 private <T> void clear(boolean set,Optional<T> old,String c,java.util.function.Consumer<T> f){if(set)old.filter(x->!id(x).equals(c)).ifPresent(f);}
 private String id(Object x){return x instanceof InventoryStatusRule r?r.getCode():((StockMovementTypeRule)x).getCode();}
 private String code(String s){return s.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+","_");}
 private InventoryStatusRuleDto dto(InventoryStatusRule r){return new InventoryStatusRuleDto(r.getCode(),r.getName(),r.isInitial(),r.isLocksWarehouse(),r.isAllowsCounting(),r.isMarksCompleted(),r.isMarksCancelled(),r.isTerminal(),r.isActive());}
 private StockMovementTypeRuleDto dto(StockMovementTypeRule r){return new StockMovementTypeRuleDto(r.getCode(),r.getName(),r.isIncreasesStock(),r.isDecreasesStock(),r.isInventoryAdjustment(),r.isActive());}
 private StockLevelRuleDto dto(StockLevelRule r){return new StockLevelRuleDto(r.getCode(),r.getName(),r.getMinRatio(),r.getMaxRatio(),r.isCountsAsLow(),r.getColorHex(),r.getSortOrder(),r.isActive());}
}

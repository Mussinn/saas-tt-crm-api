package kz.teethtech.crm.domain.warehouse.controller;

import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import kz.teethtech.crm.domain.warehouse.dto.*;
import kz.teethtech.crm.domain.warehouse.service.WarehouseRuleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/warehouse/rules")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'STOREKEEPER')")
@Tag(name = "A. Склад: динамические правила", description = "Настройка поведения склада без изменения кода и перезапуска backend")
@SecurityRequirement(name = "Bearer Authentication")
public class WarehouseRuleController {
 private final WarehouseRuleService service;

 @Operation(summary="Получить статусы инвентаризации",description="Возвращает статусы и их поведенческие флаги: начальный, блокирующий склад, разрешающий подсчёт и терминальные назначения.")
 @GetMapping("/inventory-statuses") public ResponseEntity<List<InventoryStatusRuleDto>> statuses(){return ResponseEntity.ok(service.getStatuses());}
 @Operation(summary="Создать или изменить статус инвентаризации",description="Код берётся из path. Семантические флаги уникальны: назначение нового начального/блокирующего/завершающего статуса автоматически снимается с прежнего.")
 @PutMapping("/inventory-statuses/{code}") public ResponseEntity<InventoryStatusRuleDto> status(@PathVariable String code,@Valid @RequestBody InventoryStatusRuleDto d){return ResponseEntity.ok(service.saveStatus(new InventoryStatusRuleDto(code,d.name(),d.initial(),d.locksWarehouse(),d.allowsCounting(),d.marksCompleted(),d.marksCancelled(),d.terminal(),d.active())));}
 @Operation(summary="Получить типы движений склада",description="Возвращает динамические типы прихода, расхода и корректировки инвентаризации.")
 @GetMapping("/movement-types") public ResponseEntity<List<StockMovementTypeRuleDto>> movements(){return ResponseEntity.ok(service.getMovements());}
 @Operation(summary="Создать или изменить тип движения",description="Ровно один из флагов increasesStock, decreasesStock, inventoryAdjustment должен быть true. Код берётся из path.")
 @PutMapping("/movement-types/{code}") public ResponseEntity<StockMovementTypeRuleDto> movement(@PathVariable String code,@Valid @RequestBody StockMovementTypeRuleDto d){return ResponseEntity.ok(service.saveMovement(new StockMovementTypeRuleDto(code,d.name(),d.increasesStock(),d.decreasesStock(),d.inventoryAdjustment(),d.active())));}
 @Operation(summary="Получить уровни складских остатков",description="Возвращает диапазоны отношения текущего остатка к минимальному, их цвет и признак попадания в счётчик низких остатков.")
 @GetMapping("/stock-levels") public ResponseEntity<List<StockLevelRuleDto>> levels(){return ResponseEntity.ok(service.getLevels());}
 @Operation(summary="Создать или изменить уровень остатка",description="Активные диапазоны обязаны непрерывно покрывать значения от 0 до бесконечности. maxRatio не включается в диапазон; null означает отсутствие верхней границы.")
 @PutMapping("/stock-levels/{code}") public ResponseEntity<StockLevelRuleDto> level(@PathVariable String code,@Valid @RequestBody StockLevelRuleDto d){return ResponseEntity.ok(service.saveLevel(new StockLevelRuleDto(code,d.name(),d.minRatio(),d.maxRatio(),d.countsAsLow(),d.colorHex(),d.sortOrder(),d.active())));}
}

package kz.teethtech.crm.domain.warehouse.service;

import kz.teethtech.crm.domain.warehouse.dto.*;
import kz.teethtech.crm.domain.warehouse.entity.*;
import kz.teethtech.crm.domain.warehouse.exception.*;
import kz.teethtech.crm.domain.warehouse.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ProcurementService {

 private final SupplierRepository suppliers;
 private final PurchaseOrderRepository purchases;
 private final PurchaseStatusRuleRepository statuses;
 private final NomenclatureRepository nomenclatures;
 private final StockLotRepository lots;
 private final StockService stock;

 @Transactional
 public SupplierDto createSupplier(SupplierDto d) {
  var s = new Supplier();
  s.setName(d.name());
  s.setBin(d.bin());
  s.setPhone(d.phone());
  s.setEmail(d.email());
  s.setActive(d.active());

  return dto(suppliers.save(s));
 }

 @Transactional
 public SupplierDto updateSupplier(UUID id, SupplierDto d) {
  var s = suppliers.findById(id)
          .orElseThrow(() -> new ProcurementException("Поставщик не найден"));

  s.setName(d.name());
  s.setBin(d.bin());
  s.setPhone(d.phone());
  s.setEmail(d.email());
  s.setActive(d.active());

  return dto(suppliers.save(s));
 }

 @Transactional(readOnly = true)
 public List<SupplierDto> suppliers() {
  return suppliers.findAllByActiveTrueOrderByName().stream()
          .map(this::dto)
          .toList();
 }

 @Transactional
 public PurchaseOrderDto create(PurchaseOrderCreateDto d, UUID actor) {
  var p = new PurchaseOrder();

  p.setNumber("PO-" + LocalDate.now().toString().replace("-", "") + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
  p.setSupplier(suppliers.findById(d.supplierId()).filter(Supplier::isActive).orElseThrow(() -> new ProcurementException("Поставщик не найден или отключён")));
  p.setExpectedAt(d.expectedAt());
  p.setCreatedBy(actor);
  p.setStatus(statuses.findByInitialTrueAndActiveTrue().orElseThrow(() -> new ProcurementException("Не настроен начальный статус закупки")).getCode());

  BigDecimal total = BigDecimal.ZERO;
  validateUniqueNomenclatures(d.items());
  for (var input : d.items()) {
   var item = new PurchaseOrderItem();
   item.setPurchaseOrder(p);
   item.setNomenclature(nomenclatures.findById(input.nomenclatureId()).orElseThrow(() -> new NomenclatureNotFoundException(input.nomenclatureId())));
   item.setOrderedQuantity(input.quantity());
   item.setUnitPrice(input.unitPrice());
   p.getItems().add(item);
   total = total.add(input.quantity().multiply(input.unitPrice()));
  }

  p.setTotalAmount(total);
  return dto(purchases.save(p));
 }

 @Transactional
 public PurchaseOrderDto update(UUID id, PurchaseOrderCreateDto d) {
  var p = lock(id);
  var current = statuses.findById(p.getStatus()).orElseThrow();

  if (!current.isInitial()) {
   throw new ProcurementException("Закупку можно редактировать только в начальном статусе");
  }

  p.setSupplier(suppliers.findById(d.supplierId()).filter(Supplier::isActive).orElseThrow(() -> new ProcurementException("Поставщик не найден или отключён")));
  p.setExpectedAt(d.expectedAt());

  validateUniqueNomenclatures(d.items());
  p.getItems().clear();

  BigDecimal total = BigDecimal.ZERO;
  for (var input : d.items()) {
   var item = new PurchaseOrderItem();
   item.setPurchaseOrder(p);
   item.setNomenclature(nomenclatures.findById(input.nomenclatureId()).orElseThrow(() -> new NomenclatureNotFoundException(input.nomenclatureId())));
   item.setOrderedQuantity(input.quantity());
   item.setUnitPrice(input.unitPrice());
   p.getItems().add(item);
   total = total.add(input.quantity().multiply(input.unitPrice()));
  }

  p.setTotalAmount(total);
  return dto(purchases.save(p));
 }

 @Transactional
 public PurchaseOrderDto submit(UUID id) {
  var p = lock(id);
  var current = statuses.findById(p.getStatus()).orElseThrow();

  if (!current.isInitial()) {
   throw new ProcurementException("Закупку нельзя отправить из текущего статуса");
  }

  p.setStatus(statuses.findByOrderedTrueAndActiveTrue().orElseThrow(() -> new ProcurementException("Не настроен статус заказанной закупки")).getCode());
  return dto(p);
 }

 @Transactional
 public PurchaseOrderDto receive(UUID id, PurchaseReceiptDto receipt) {
  var p = lock(id);
  var priorReceipt = lots.findFirstByReceiptId(receipt.receiptId());
  if (priorReceipt.isPresent()) {
   UUID priorPurchaseId = priorReceipt.get().getPurchaseItem().getPurchaseOrder().getId();
   if (!priorPurchaseId.equals(p.getId())) {
    throw new ProcurementException("receiptId уже использован для другой закупки");
   }
   return dto(p);
  }
  var current = statuses.findById(p.getStatus()).orElseThrow(() -> new ProcurementException("Неизвестный статус закупки"));

  if (!current.isAllowsReceipt()) {
   throw new ProcurementException("Приёмка запрещена в текущем статусе");
  }

  Set<UUID> receiptItemIds = new HashSet<>();
  for (var r : receipt.items()) {
   if (!receiptItemIds.add(r.itemId())) {
    throw new ProcurementException("Позиция закупки не должна повторяться в одной приёмке");
   }
   if (r.expiresAt() != null && r.expiresAt().isBefore(LocalDate.now())) {
    throw new ProcurementException("Нельзя принять уже просроченную партию");
   }
   var item = p.getItems().stream()
           .filter(i -> i.getId().equals(r.itemId()))
           .findFirst()
           .orElseThrow(() -> new ProcurementException("Позиция не относится к закупке"));

   BigDecimal remaining = item.getOrderedQuantity().subtract(item.getReceivedQuantity());
   if (r.quantity().compareTo(remaining) > 0) {
    throw new ProcurementException("Принято больше заказанного: " + item.getNomenclature().getName());
   }

   var lot = new StockLot();
   lot.setNomenclature(item.getNomenclature());
   lot.setPurchaseItem(item);
   lot.setReceiptId(receipt.receiptId());
   lot.setLotNumber(r.lotNumber());
   lot.setExpiresAt(r.expiresAt());
   lot.setInitialQuantity(r.quantity());
   lot.setRemainingQuantity(r.quantity());
   lot.setUnitCost(item.getUnitPrice());
   lot = lots.save(lot);

   stock.receive(
           item.getNomenclature().getId(),
           r.quantity(),
           "Приёмка закупки " + p.getNumber() + ", партия " + r.lotNumber(),
           "PURCHASE_RECEIPT",
           lot.getId(),
           item.getUnitPrice()
   );

   item.setReceivedQuantity(item.getReceivedQuantity().add(r.quantity()));
  }

  boolean complete = p.getItems().stream()
          .allMatch(i -> i.getReceivedQuantity().compareTo(i.getOrderedQuantity()) == 0);

  p.setStatus((complete ? statuses.findByCompleteTrueAndActiveTrue() : statuses.findByPartialTrueAndActiveTrue())
          .orElseThrow(() -> new ProcurementException("Не настроен статус приёмки")).getCode());

  if (complete) {
   p.setReceivedAt(ZonedDateTime.now());
  }

  return dto(p);
 }

 @Transactional(readOnly = true)
 public Page<PurchaseOrderDto> all(Pageable pageable) {
  return purchases.findAllByOrderByCreatedAtDesc(pageable).map(this::dto);
 }

 private PurchaseOrder lock(UUID id) {
  return purchases.findForUpdate(id)
          .orElseThrow(() -> new ProcurementException("Закупка не найдена"));
 }

 private SupplierDto dto(Supplier s) {
  return new SupplierDto(s.getId(), s.getName(), s.getBin(), s.getPhone(), s.getEmail(), s.isActive());
 }

 private PurchaseOrderDto dto(PurchaseOrder p) {
  BigDecimal receivedAmount = p.getItems().stream()
          .map(i -> i.getReceivedQuantity().multiply(i.getUnitPrice()))
          .reduce(BigDecimal.ZERO, BigDecimal::add);
  return new PurchaseOrderDto(
          p.getId(),
          p.getNumber(),
          p.getSupplier().getId(),
          p.getSupplier().getName(),
          p.getStatus(),
          p.getExpectedAt(),
          p.getReceivedAt(),
          p.getTotalAmount(),
          receivedAmount,
          p.getItems().stream()
                  .map(i -> new PurchaseOrderDto.Item(
                          i.getId(),
                          i.getNomenclature().getId(),
                          i.getNomenclature().getName(),
                          i.getOrderedQuantity(),
                          i.getReceivedQuantity(),
                          i.getUnitPrice(),
                          i.getReceivedQuantity().multiply(i.getUnitPrice())
                  ))
                  .toList()
  );
 }

 private void validateUniqueNomenclatures(List<PurchaseItemCreateDto> items) {
  Set<UUID> ids = new HashSet<>();
  for (PurchaseItemCreateDto item : items) {
   if (!ids.add(item.nomenclatureId())) {
    throw new ProcurementException("Номенклатура не должна повторяться в одной закупке");
   }
  }
 }
}

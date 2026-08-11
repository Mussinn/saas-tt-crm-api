package kz.teethtech.crm.domain.warehouse.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.warehouse.dto.*;
import kz.teethtech.crm.domain.warehouse.service.ProcurementService;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController @RequestMapping("/warehouse/procurement") @RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER')")
@Tag(name="A. Склад: закупки и партии", description="Поставщики, заказы поставщикам и частичная приёмка партий")
@SecurityRequirement(name="Bearer Authentication")
public class ProcurementController {

    private final ProcurementService service;

    @Operation(summary="Создать поставщика")
    @PostMapping("/suppliers")
    public ResponseEntity<SupplierDto> createSupplier(@Valid @RequestBody SupplierDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createSupplier(dto));
    }

    @Operation(summary="Изменить поставщика")
    @PutMapping("/suppliers/{id}")
    public SupplierDto updateSupplier(@PathVariable UUID id, @Valid @RequestBody SupplierDto dto) {
        return service.updateSupplier(id, dto);
    }

    @Operation(summary="Получить поставщиков")
    @GetMapping("/suppliers")
    public List<SupplierDto> suppliers() {
        return service.suppliers();
    }

    @Operation(summary="Создать заказ поставщику")
    @PostMapping("/orders")
    public ResponseEntity<PurchaseOrderDto> create(@Valid @RequestBody PurchaseOrderCreateDto dto,
                                                   @Parameter(hidden=true) @AuthenticationPrincipal(expression="id") UUID actor) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(dto, actor));
    }

    @Operation(summary="Изменить заказ поставщику")
    @PutMapping("/orders/{id}")
    public PurchaseOrderDto update(@PathVariable UUID id,
                                   @Valid @RequestBody PurchaseOrderCreateDto dto) {
        return service.update(id, dto);
    }

    @Operation(summary="Отправить закупку в работу")
    @PatchMapping("/orders/{id}/submit")
    public PurchaseOrderDto submit(@PathVariable UUID id) {
        return service.submit(id);
    }

    @Operation(summary="Принять позиции закупки", description="Разрешает частичную приёмку и создаёт складские партии.")
    @PostMapping("/orders/{id}/receipts")
    public PurchaseOrderDto receive(@PathVariable UUID id,
                                    @Valid @RequestBody PurchaseReceiptDto dto) {
        return service.receive(id, dto);
    }

    @Operation(summary="Получить закупки")
    @GetMapping("/orders")
    public Page<PurchaseOrderDto> all(@ParameterObject @PageableDefault(size=30) Pageable pageable) {
        return service.all(pageable);
    }
}
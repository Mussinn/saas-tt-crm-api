package kz.teethtech.crm.domain.finance.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.finance.dto.*;
import kz.teethtech.crm.domain.finance.service.InvoiceService;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController @RequestMapping("/finance/invoices") @RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','FINANCIER')")
@Tag(name="9. Финансы: счета и оплаты", description="Счета клиникам, оплаты и сторнирование")
@SecurityRequirement(name="Bearer Authentication")
public class InvoiceController {

    private final InvoiceService service;

    @Operation(summary="Создать счёт")
    @PostMapping
    public ResponseEntity<InvoiceDto> create(@Valid @RequestBody InvoiceCreateDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(dto));
    }

    @Operation(summary="Выставить счёт")
    @PatchMapping("/{id}/issue")
    public InvoiceDto issue(@PathVariable UUID id) {
        return service.issue(id);
    }

    @Operation(summary="Зарегистрировать оплату",description="Поддерживает частичную оплату и проверяет закрытый период.")
    @PostMapping("/{id}/payments")
    public PaymentDto pay(@PathVariable UUID id,
                          @Valid @RequestBody PaymentCreateDto dto,
                          @Parameter(hidden=true) @AuthenticationPrincipal(expression="id") UUID actor) {
        return service.pay(id,dto,actor);
    }

    @Operation(summary="Сторнировать оплату")
    @PostMapping("/payments/{id}/reverse")
    public PaymentDto reverse(@PathVariable UUID id,@RequestBody Map<String,String> body) {
        return service.reverse(id,body.get("reason"));
    }

    @Operation(summary="Получить счета", description="Поддерживает необязательные фильтры по заказу и клинике.")
    @GetMapping
    public Page<InvoiceDto> all(
            @RequestParam(required=false) UUID orderId,
            @RequestParam(required=false) UUID clinicId,
            @ParameterObject @PageableDefault(size=30) Pageable pageable
    ) {
        return service.all(orderId, clinicId, pageable);
    }

    @Operation(summary="Получить данные заказа для выставления счёта")
    @GetMapping("/orders/{orderId}/billing-summary")
    public BillingSummaryDto billingSummary(@PathVariable UUID orderId) {
        return service.billingSummary(orderId);
    }

    @Operation(summary="Получить заказы с невыставленным остатком")
    @GetMapping("/orders/pending-invoicing")
    public Page<BillingSummaryDto> pendingInvoicing(
            @ParameterObject @PageableDefault(size=30) Pageable pageable
    ) {
        return service.pendingInvoicing(pageable);
    }
    @Operation(summary="Получить оплаты счёта") @GetMapping("/{id}/payments") public List<PaymentDto> payments(@PathVariable UUID id){return service.payments(id);}
}

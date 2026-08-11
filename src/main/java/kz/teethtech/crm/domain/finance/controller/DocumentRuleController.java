package kz.teethtech.crm.domain.finance.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.finance.dto.DocumentRuleDtos.*;
import kz.teethtech.crm.domain.finance.service.DocumentRuleService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/document-rules")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name="A. Динамические правила документов", description="Статусы счетов, способы оплаты и статусы закупок без перезапуска backend")
@SecurityRequirement(name="Bearer Authentication")
public class DocumentRuleController {
    private final DocumentRuleService service;

    @GetMapping("/invoice-statuses")
    @Operation(summary="Получить статусы счетов")
    public List<InvoiceStatus> invoiceStatuses() {
        return service.invoiceStatuses();
    }

    @PutMapping("/invoice-statuses/{code}")
    @Operation(summary="Создать или изменить статус счета", description="Системные назначения уникальны; обязательные назначения нельзя удалить или отключить без замены.")
    public InvoiceStatus saveInvoice(@PathVariable String code,@Valid @RequestBody InvoiceStatus dto) {
        return service.saveInvoiceStatus(code,dto);
    }

    @GetMapping("/payment-methods")
    @Operation(summary="Получить способы оплаты")
    public List<PaymentMethod> paymentMethods() {
        return service.paymentMethods();
    }

    @PutMapping("/payment-methods/{code}")
    @Operation(summary="Создать, переименовать или отключить способ оплаты")
    public PaymentMethod saveMethod(@PathVariable String code,@Valid @RequestBody PaymentMethod dto) {
        return service.savePaymentMethod(code,dto);
    }

    @GetMapping("/purchase-statuses")
    @Operation(summary="Получить статусы закупок")
    public List<PurchaseStatus> purchaseStatuses() {
        return service.purchaseStatuses();
    }

    @PutMapping("/purchase-statuses/{code}")
    @Operation(summary="Создать или изменить статус закупки", description="Системные назначения уникальны; обязательные назначения защищены.")
    public PurchaseStatus savePurchase(@PathVariable String code,@Valid @RequestBody PurchaseStatus dto) {
        return service.savePurchaseStatus(code,dto);
    }
}

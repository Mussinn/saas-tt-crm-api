package kz.teethtech.crm.domain.finance.service;

import kz.teethtech.crm.domain.finance.dto.DocumentRuleDtos.*;
import kz.teethtech.crm.domain.finance.entity.InvoiceStatusRule;
import kz.teethtech.crm.domain.finance.entity.PaymentMethodRule;
import kz.teethtech.crm.domain.finance.exception.FinanceDocumentException;
import kz.teethtech.crm.domain.finance.repository.InvoiceStatusRuleRepository;
import kz.teethtech.crm.domain.finance.repository.PaymentMethodRuleRepository;
import kz.teethtech.crm.domain.warehouse.entity.PurchaseStatusRule;
import kz.teethtech.crm.domain.warehouse.repository.PurchaseStatusRuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class DocumentRuleService {

    private final InvoiceStatusRuleRepository invoiceStatuses;
    private final PaymentMethodRuleRepository paymentMethods;
    private final PurchaseStatusRuleRepository purchaseStatuses;

    @Transactional(readOnly = true)
    public List<InvoiceStatus> invoiceStatuses() {
        return invoiceStatuses.findAll().stream()
                .map(this::dto)
                .toList();
    }

    @Transactional
    public InvoiceStatus saveInvoiceStatus(String rawCode, InvoiceStatus d) {
        String code = code(rawCode);
        int meanings = count(d.initial(), d.issued(), d.partial(), d.paid(), d.cancelled());

        if (meanings > 1) {
            throw new FinanceDocumentException("Статус счёта может иметь только одно системное назначение");
        }

        var e = invoiceStatuses.findById(code).orElseGet(InvoiceStatusRule::new);
        e.setCode(code);
        e.setName(d.name().trim());
        e.setInitial(d.initial());
        e.setIssued(d.issued());
        e.setPartial(d.partial());
        e.setPaid(d.paid());
        e.setCancelled(d.cancelled());
        e.setActive(d.active());

        if (d.active()) {
            clearInvoiceMeaning(code, d);
        }

        invoiceStatuses.save(e);
        validateInvoiceRequired();
        return dto(e);
    }

    @Transactional(readOnly = true)
    public List<PaymentMethod> paymentMethods() {
        return paymentMethods.findAll().stream()
                .map(this::dto)
                .toList();
    }

    @Transactional
    public PaymentMethod savePaymentMethod(String rawCode, PaymentMethod d) {
        String code = code(rawCode);
        var e = paymentMethods.findById(code).orElseGet(PaymentMethodRule::new);

        e.setCode(code);
        e.setName(d.name().trim());
        e.setActive(d.active());

        return dto(paymentMethods.save(e));
    }

    @Transactional(readOnly = true)
    public List<PurchaseStatus> purchaseStatuses() {
        return purchaseStatuses.findAll().stream()
                .map(this::dto)
                .toList();
    }

    @Transactional
    public PurchaseStatus savePurchaseStatus(String rawCode, PurchaseStatus d) {
        String code = code(rawCode);
        int meanings = count(d.initial(), d.ordered(), d.partial(), d.complete(), d.cancelled());

        if (meanings > 1) {
            throw new FinanceDocumentException("Статус закупки может иметь только одно системное назначение");
        }

        var e = purchaseStatuses.findById(code).orElseGet(PurchaseStatusRule::new);
        e.setCode(code);
        e.setName(d.name().trim());
        e.setInitial(d.initial());
        e.setOrdered(d.ordered());
        e.setPartial(d.partial());
        e.setAllowsReceipt(d.allowsReceipt());
        e.setComplete(d.complete());
        e.setCancelled(d.cancelled());
        e.setActive(d.active());

        if (d.active()) {
            clearPurchaseMeaning(code, d);
        }

        purchaseStatuses.save(e);
        validatePurchaseRequired();
        return dto(e);
    }

    private void clearInvoiceMeaning(String code, InvoiceStatus d) {
        for (var e : invoiceStatuses.findAll()) {
            if (!e.getCode().equals(code)) {
                if (d.initial()) e.setInitial(false);
                if (d.issued()) e.setIssued(false);
                if (d.partial()) e.setPartial(false);
                if (d.paid()) e.setPaid(false);
                if (d.cancelled()) e.setCancelled(false);
            }
        }
    }

    private void clearPurchaseMeaning(String code, PurchaseStatus d) {
        for (var e : purchaseStatuses.findAll()) {
            if (!e.getCode().equals(code)) {
                if (d.initial()) e.setInitial(false);
                if (d.ordered()) e.setOrdered(false);
                if (d.partial()) e.setPartial(false);
                if (d.complete()) e.setComplete(false);
                if (d.cancelled()) e.setCancelled(false);
            }
        }
    }

    private void validateInvoiceRequired() {
        if (invoiceStatuses.findByInitialTrueAndActiveTrue().isEmpty() ||
                invoiceStatuses.findByIssuedTrueAndActiveTrue().isEmpty() ||
                invoiceStatuses.findByPartialTrueAndActiveTrue().isEmpty() ||
                invoiceStatuses.findByPaidTrueAndActiveTrue().isEmpty()) {
            throw new FinanceDocumentException("Обязательны активные назначения: initial, issued, partial и paid");
        }
    }

    private void validatePurchaseRequired() {
        if (purchaseStatuses.findByInitialTrueAndActiveTrue().isEmpty() ||
                purchaseStatuses.findByOrderedTrueAndActiveTrue().isEmpty() ||
                purchaseStatuses.findByPartialTrueAndActiveTrue().isEmpty() ||
                purchaseStatuses.findByCompleteTrueAndActiveTrue().isEmpty()) {
            throw new FinanceDocumentException("Обязательны активные назначения закупки: initial, ordered, partial и complete");
        }
    }

    private String code(String value) {
        String code = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
        if (!code.matches("[A-Z][A-Z0-9_]{1,63}")) {
            throw new FinanceDocumentException("Некорректный код правила");
        }
        return code;
    }

    private int count(boolean... values) {
        int n = 0;
        for (boolean v : values) {
            if (v) n++;
        }
        return n;
    }

    private InvoiceStatus dto(InvoiceStatusRule e) {
        return new InvoiceStatus(
                e.getCode(), e.getName(), e.isInitial(), e.isIssued(),
                e.isPartial(), e.isPaid(), e.isCancelled(), e.isActive()
        );
    }

    private PaymentMethod dto(PaymentMethodRule e) {
        return new PaymentMethod(e.getCode(), e.getName(), e.isActive());
    }

    private PurchaseStatus dto(PurchaseStatusRule e) {
        return new PurchaseStatus(
                e.getCode(), e.getName(), e.isInitial(), e.isOrdered(),
                e.isPartial(), e.isAllowsReceipt(), e.isComplete(), e.isCancelled(), e.isActive()
        );
    }
}
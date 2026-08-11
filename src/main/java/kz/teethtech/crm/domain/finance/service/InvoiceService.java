package kz.teethtech.crm.domain.finance.service;

import kz.teethtech.crm.domain.clinic.exception.ClinicNotFoundException;
import kz.teethtech.crm.domain.clinic.repository.ClinicRepository;
import kz.teethtech.crm.domain.finance.dto.BillingSummaryDto;
import kz.teethtech.crm.domain.finance.dto.InvoiceCreateDto;
import kz.teethtech.crm.domain.finance.dto.InvoiceDto;
import kz.teethtech.crm.domain.finance.dto.PaymentCreateDto;
import kz.teethtech.crm.domain.finance.dto.PaymentDto;
import kz.teethtech.crm.domain.finance.entity.Invoice;
import kz.teethtech.crm.domain.finance.entity.InvoicePayment;
import kz.teethtech.crm.domain.finance.entity.InvoiceStatusRule;
import kz.teethtech.crm.domain.finance.exception.FinanceDocumentException;
import kz.teethtech.crm.domain.finance.repository.FinancePeriodRepository;
import kz.teethtech.crm.domain.finance.repository.InvoicePaymentRepository;
import kz.teethtech.crm.domain.finance.repository.InvoiceRepository;
import kz.teethtech.crm.domain.finance.repository.InvoiceStatusRuleRepository;
import kz.teethtech.crm.domain.finance.repository.PaymentMethodRuleRepository;
import kz.teethtech.crm.domain.order.entity.Order;
import kz.teethtech.crm.domain.order.exception.OrderNotFoundException;
import kz.teethtech.crm.domain.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InvoiceService {

    private final InvoiceRepository invoices;
    private final InvoicePaymentRepository payments;
    private final FinancePeriodRepository periods;
    private final InvoiceStatusRuleRepository statuses;
    private final PaymentMethodRuleRepository methods;
    private final ClinicRepository clinics;
    private final OrderRepository orders;

    @Transactional
    public InvoiceDto create(InvoiceCreateDto request) {
        assertOpen(LocalDate.now());

        Order order = null;
        if (request.orderId() != null) {
            order = orders.findForBillingUpdate(request.orderId())
                    .orElseThrow(() -> new OrderNotFoundException(request.orderId()));
            UUID orderClinicId = order.getPatientCard().getClinic().getId();
            if (!orderClinicId.equals(request.clinicId())) {
                throw new FinanceDocumentException("Выбранная клиника не соответствует клинике заказа");
            }

            BigDecimal remaining = remainingToInvoice(order, invoices.findByOrder_IdOrderByCreatedAtDesc(order.getId()));
            if (request.amount().compareTo(remaining) > 0) {
                throw new FinanceDocumentException(
                        "Сумма счёта превышает остаток к выставлению. Доступно: " + remaining
                );
            }
        }

        Invoice invoice = new Invoice();
        invoice.setInvoiceNumber("INV-" + LocalDate.now().toString().replace("-", "") + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        invoice.setClinic(clinics.findById(request.clinicId())
                .orElseThrow(() -> new ClinicNotFoundException(request.clinicId())));
        invoice.setOrder(order);
        invoice.setAmount(request.amount());
        invoice.setDueAt(request.dueAt());
        invoice.setComment(request.comment());
        invoice.setStatus(initialStatus().getCode());
        return dto(invoices.save(invoice));
    }

    @Transactional
    public InvoiceDto issue(UUID id) {
        Invoice invoice = lock(id);
        assertOpen(LocalDate.now());
        if (!invoice.getStatus().equals(initialStatus().getCode())) {
            throw new FinanceDocumentException("Выставить можно только счёт в начальном статусе");
        }
        invoice.setStatus(issuedStatus().getCode());
        invoice.setIssuedAt(ZonedDateTime.now());
        return dto(invoice);
    }

    @Transactional
    public PaymentDto pay(UUID id, PaymentCreateDto request, UUID actor) {
        Invoice invoice = lock(id);
        ZonedDateTime paidAt = request.paidAt() == null ? ZonedDateTime.now() : request.paidAt();
        assertOpen(paidAt.toLocalDate());

        Set<String> payableStatuses = Set.of(issuedStatus().getCode(), partialStatus().getCode());
        if (!payableStatuses.contains(invoice.getStatus())) {
            throw new FinanceDocumentException("Оплату можно зарегистрировать только для выставленного счёта");
        }

        String method = request.paymentMethod().trim().toUpperCase(Locale.ROOT);
        if (!methods.existsByCodeAndActiveTrue(method)) {
            throw new FinanceDocumentException("Способ оплаты отключён или не существует");
        }
        if (invoice.getPaidAmount().add(request.amount()).compareTo(invoice.getAmount()) > 0) {
            throw new FinanceDocumentException("Сумма оплаты превышает остаток счёта");
        }

        InvoicePayment payment = new InvoicePayment();
        payment.setInvoice(invoice);
        payment.setAmount(request.amount());
        payment.setPaymentMethod(method);
        payment.setExternalReference(request.externalReference());
        payment.setPaidAt(paidAt);
        payment.setCreatedBy(actor);

        invoice.setPaidAmount(invoice.getPaidAmount().add(request.amount()));
        invoice.setStatus(invoice.getPaidAmount().compareTo(invoice.getAmount()) == 0
                ? paidStatus().getCode()
                : partialStatus().getCode());
        if (invoice.getOrder() != null) {
            invoice.getOrder().setPaidAmount(invoice.getOrder().getPaidAmount().add(request.amount()));
        }
        return paymentDto(payments.save(payment));
    }

    @Transactional
    public PaymentDto reverse(UUID paymentId, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new FinanceDocumentException("Укажите причину сторнирования");
        }
        InvoicePayment payment = payments.findById(paymentId)
                .orElseThrow(() -> new FinanceDocumentException("Платёж не найден"));
        if (payment.getReversedAt() != null) {
            throw new FinanceDocumentException("Платёж уже сторнирован");
        }
        assertOpen(LocalDate.now());

        Invoice invoice = lock(payment.getInvoice().getId());
        payment.setReversedAt(ZonedDateTime.now());
        payment.setReversalReason(reason.trim());
        invoice.setPaidAmount(invoice.getPaidAmount().subtract(payment.getAmount()));
        invoice.setStatus(invoice.getPaidAmount().signum() == 0
                ? issuedStatus().getCode()
                : partialStatus().getCode());
        if (invoice.getOrder() != null) {
            invoice.getOrder().setPaidAmount(invoice.getOrder().getPaidAmount().subtract(payment.getAmount()));
        }
        return paymentDto(payment);
    }

    @Transactional(readOnly = true)
    public Page<InvoiceDto> all(UUID orderId, UUID clinicId, Pageable pageable) {
        return invoices.findAllFiltered(orderId, clinicId, pageable).map(this::dto);
    }

    @Transactional(readOnly = true)
    public List<PaymentDto> payments(UUID id) {
        if (!invoices.existsById(id)) {
            throw new FinanceDocumentException("Счёт не найден");
        }
        return payments.findByInvoice_IdOrderByPaidAtDesc(id).stream().map(this::paymentDto).toList();
    }

    @Transactional(readOnly = true)
    public BillingSummaryDto billingSummary(UUID orderId) {
        Order order = orders.findByIdWithRelations(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        return billingSummary(order);
    }

    @Transactional(readOnly = true)
    public Page<BillingSummaryDto> pendingInvoicing(Pageable pageable) {
        List<String> cancelled = cancelledStatusCodes();
        return orders.findPendingInvoicing(cancelled, pageable).map(this::billingSummary);
    }

    private BillingSummaryDto billingSummary(Order order) {
        List<Invoice> orderInvoices = invoices.findByOrder_IdOrderByCreatedAtDesc(order.getId());
        Set<String> cancelled = Set.copyOf(cancelledStatusCodes());
        BigDecimal invoiced = orderInvoices.stream()
                .filter(invoice -> !cancelled.contains(invoice.getStatus()))
                .map(Invoice::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal paid = orderInvoices.stream()
                .filter(invoice -> !cancelled.contains(invoice.getStatus()))
                .map(Invoice::getPaidAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal total = zeroIfNull(order.getTotalAmount());
        BigDecimal remaining = total.subtract(invoiced).max(BigDecimal.ZERO);
        BigDecimal outstanding = invoiced.subtract(paid).max(BigDecimal.ZERO);

        return new BillingSummaryDto(
                order.getId(),
                order.getOrderNumber(),
                order.getPatientCard().getClinic().getId(),
                order.getPatientCard().getClinic().getName(),
                order.getPatientCard().getFullName(),
                total,
                invoiced,
                paid,
                remaining,
                outstanding,
                orderInvoices.stream().map(this::dto).toList()
        );
    }

    private BigDecimal remainingToInvoice(Order order, List<Invoice> orderInvoices) {
        Set<String> cancelled = Set.copyOf(cancelledStatusCodes());
        BigDecimal alreadyInvoiced = orderInvoices.stream()
                .filter(invoice -> !cancelled.contains(invoice.getStatus()))
                .map(Invoice::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return zeroIfNull(order.getTotalAmount()).subtract(alreadyInvoiced).max(BigDecimal.ZERO);
    }

    private List<String> cancelledStatusCodes() {
        List<String> codes = statuses.findAllByCancelledTrue().stream()
                .map(InvoiceStatusRule::getCode)
                .collect(Collectors.toList());
        // В штатной конфигурации CANCELLED всегда существует; значение гарантирует валидный NOT IN.
        return codes.isEmpty() ? List.of("__NO_CANCELLED_STATUS__") : codes;
    }

    private Invoice lock(UUID id) {
        return invoices.findForUpdate(id)
                .orElseThrow(() -> new FinanceDocumentException("Счёт не найден"));
    }

    private void assertOpen(LocalDate date) {
        if (periods.isClosed(date)) {
            throw new FinanceDocumentException("Финансовый период закрыт: " + date);
        }
    }

    private InvoiceStatusRule initialStatus() {
        return statuses.findByInitialTrueAndActiveTrue()
                .orElseThrow(() -> new FinanceDocumentException("Не настроен начальный статус счёта"));
    }

    private InvoiceStatusRule issuedStatus() {
        return statuses.findByIssuedTrueAndActiveTrue()
                .orElseThrow(() -> new FinanceDocumentException("Не настроен статус выставленного счёта"));
    }

    private InvoiceStatusRule partialStatus() {
        return statuses.findByPartialTrueAndActiveTrue()
                .orElseThrow(() -> new FinanceDocumentException("Не настроен статус частичной оплаты"));
    }

    private InvoiceStatusRule paidStatus() {
        return statuses.findByPaidTrueAndActiveTrue()
                .orElseThrow(() -> new FinanceDocumentException("Не настроен статус оплаты"));
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private InvoiceDto dto(Invoice invoice) {
        return new InvoiceDto(
                invoice.getId(),
                invoice.getInvoiceNumber(),
                invoice.getClinic().getId(),
                invoice.getOrder() == null ? null : invoice.getOrder().getId(),
                invoice.getStatus(),
                invoice.getAmount(),
                invoice.getPaidAmount(),
                invoice.getIssuedAt(),
                invoice.getDueAt(),
                invoice.getComment()
        );
    }

    private PaymentDto paymentDto(InvoicePayment payment) {
        return new PaymentDto(
                payment.getId(),
                payment.getInvoice().getId(),
                payment.getAmount(),
                payment.getPaymentMethod(),
                payment.getExternalReference(),
                payment.getPaidAt(),
                payment.getReversedAt(),
                payment.getReversalReason()
        );
    }
}

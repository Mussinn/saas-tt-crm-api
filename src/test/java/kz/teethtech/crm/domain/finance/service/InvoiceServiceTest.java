package kz.teethtech.crm.domain.finance.service;

import kz.teethtech.crm.domain.clinic.entity.Clinic;
import kz.teethtech.crm.domain.clinic.entity.ClinicUserCard;
import kz.teethtech.crm.domain.clinic.repository.ClinicRepository;
import kz.teethtech.crm.domain.finance.dto.BillingSummaryDto;
import kz.teethtech.crm.domain.finance.dto.InvoiceCreateDto;
import kz.teethtech.crm.domain.finance.entity.Invoice;
import kz.teethtech.crm.domain.finance.entity.InvoiceStatusRule;
import kz.teethtech.crm.domain.finance.exception.FinanceDocumentException;
import kz.teethtech.crm.domain.finance.repository.FinancePeriodRepository;
import kz.teethtech.crm.domain.finance.repository.InvoicePaymentRepository;
import kz.teethtech.crm.domain.finance.repository.InvoiceRepository;
import kz.teethtech.crm.domain.finance.repository.InvoiceStatusRuleRepository;
import kz.teethtech.crm.domain.finance.repository.PaymentMethodRuleRepository;
import kz.teethtech.crm.domain.order.entity.Order;
import kz.teethtech.crm.domain.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvoiceServiceTest {

    @Mock private InvoiceRepository invoices;
    @Mock private InvoicePaymentRepository payments;
    @Mock private FinancePeriodRepository periods;
    @Mock private InvoiceStatusRuleRepository statuses;
    @Mock private PaymentMethodRuleRepository methods;
    @Mock private ClinicRepository clinics;
    @Mock private OrderRepository orders;

    @InjectMocks private InvoiceService service;

    private UUID orderId;
    private UUID clinicId;
    private Order order;
    private Clinic clinic;

    @BeforeEach
    void setUp() {
        orderId = UUID.randomUUID();
        clinicId = UUID.randomUUID();

        clinic = new Clinic();
        clinic.setId(clinicId);
        clinic.setName("Dental Clinic");

        ClinicUserCard patient = new ClinicUserCard();
        patient.setFullName("Иванов Иван");
        patient.setClinic(clinic);

        order = new Order();
        order.setId(orderId);
        order.setOrderNumber("ORD-TEST");
        order.setPatientCard(patient);
        order.setTotalAmount(new BigDecimal("150000.00"));
        order.setPaidAmount(BigDecimal.ZERO);
    }

    @Test
    void createRejectsAmountAboveRemainingToInvoice() {
        Invoice existing = invoice("ISSUED", "50000.00", "0.00");
        when(periods.isClosed(org.mockito.ArgumentMatchers.any())).thenReturn(false);
        when(orders.findForBillingUpdate(orderId)).thenReturn(Optional.of(order));
        when(invoices.findByOrder_IdOrderByCreatedAtDesc(orderId)).thenReturn(List.of(existing));
        when(statuses.findAllByCancelledTrue()).thenReturn(List.of(cancelledStatus()));

        InvoiceCreateDto request = new InvoiceCreateDto(
                clinicId, orderId, new BigDecimal("100000.01"), null, null
        );

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(FinanceDocumentException.class)
                .hasMessageContaining("Доступно: 100000.00");
    }

    @Test
    void createRejectsClinicThatDoesNotOwnOrder() {
        when(periods.isClosed(org.mockito.ArgumentMatchers.any())).thenReturn(false);
        when(orders.findForBillingUpdate(orderId)).thenReturn(Optional.of(order));

        InvoiceCreateDto request = new InvoiceCreateDto(
                UUID.randomUUID(), orderId, new BigDecimal("1000.00"), null, null
        );

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(FinanceDocumentException.class)
                .hasMessageContaining("не соответствует клинике заказа");
    }

    @Test
    void billingSummaryExcludesCancelledInvoiceAndCalculatesBalances() {
        Invoice active = invoice("PARTIALLY_PAID", "50000.00", "30000.00");
        Invoice cancelled = invoice("CANCELLED", "20000.00", "0.00");
        when(orders.findByIdWithRelations(orderId)).thenReturn(Optional.of(order));
        when(invoices.findByOrder_IdOrderByCreatedAtDesc(orderId))
                .thenReturn(List.of(active, cancelled));
        when(statuses.findAllByCancelledTrue()).thenReturn(List.of(cancelledStatus()));

        BillingSummaryDto summary = service.billingSummary(orderId);

        assertThat(summary.orderTotalAmount()).isEqualByComparingTo("150000.00");
        assertThat(summary.invoicedAmount()).isEqualByComparingTo("50000.00");
        assertThat(summary.paidAmount()).isEqualByComparingTo("30000.00");
        assertThat(summary.remainingToInvoice()).isEqualByComparingTo("100000.00");
        assertThat(summary.outstandingAmount()).isEqualByComparingTo("20000.00");
        assertThat(summary.invoices()).hasSize(2);
    }

    private Invoice invoice(String status, String amount, String paidAmount) {
        Invoice invoice = new Invoice();
        invoice.setId(UUID.randomUUID());
        invoice.setInvoiceNumber("INV-" + invoice.getId());
        invoice.setClinic(clinic);
        invoice.setOrder(order);
        invoice.setStatus(status);
        invoice.setAmount(new BigDecimal(amount));
        invoice.setPaidAmount(new BigDecimal(paidAmount));
        return invoice;
    }

    private InvoiceStatusRule cancelledStatus() {
        InvoiceStatusRule status = new InvoiceStatusRule();
        status.setCode("CANCELLED");
        status.setCancelled(true);
        status.setActive(true);
        return status;
    }
}

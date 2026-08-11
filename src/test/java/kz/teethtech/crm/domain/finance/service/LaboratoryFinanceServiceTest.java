package kz.teethtech.crm.domain.finance.service;

import kz.teethtech.crm.domain.finance.dto.LaboratoryFinancialReportDto;
import kz.teethtech.crm.domain.finance.entity.Invoice;
import kz.teethtech.crm.domain.finance.entity.InvoicePayment;
import kz.teethtech.crm.domain.finance.entity.SalaryPaymentTypeRule;
import kz.teethtech.crm.domain.finance.entity.SalaryStatement;
import kz.teethtech.crm.domain.finance.entity.SalaryStatementStatusRule;
import kz.teethtech.crm.domain.finance.exception.FinanceDocumentException;
import kz.teethtech.crm.domain.finance.repository.InvoicePaymentRepository;
import kz.teethtech.crm.domain.finance.repository.SalaryStatementRepository;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.repository.OrderTaskRepository;
import kz.teethtech.crm.domain.warehouse.entity.Nomenclature;
import kz.teethtech.crm.domain.warehouse.entity.StockMovement;
import kz.teethtech.crm.domain.warehouse.entity.StockMovementTypeRule;
import kz.teethtech.crm.domain.warehouse.repository.StockMovementRepository;
import kz.teethtech.crm.domain.warehouse.repository.TaskStageMaterialUsageRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LaboratoryFinanceServiceTest {

    @Mock private OrderTaskRepository orderTaskRepository;
    @Mock private SalaryStatementRepository salaryStatementRepository;
    @Mock private InvoicePaymentRepository invoicePaymentRepository;
    @Mock private StockMovementRepository stockMovementRepository;
    @Mock private TaskStageMaterialUsageRepository taskStageMaterialUsageRepository;

    @InjectMocks
    private LaboratoryFinanceService service;

    @Test
    void calculateFinancialReport() {
        ZonedDateTime start = ZonedDateTime.parse("2026-01-01T00:00:00Z");
        ZonedDateTime end = ZonedDateTime.parse("2026-01-31T23:59:59Z");

        OrderTask task = new OrderTask();
        task.setQuantity(2);
        task.setPricePerUnit(new BigDecimal("100.00"));
        task.setDiscountPercent(new BigDecimal("10"));

        User employee = new User();
        employee.setName("Техник");

        SalaryPaymentTypeRule paymentType = new SalaryPaymentTypeRule();
        paymentType.setName("Сдельная");
        SalaryStatementStatusRule status = new SalaryStatementStatusRule();
        status.setName("Оплачено");

        SalaryStatement statement = new SalaryStatement();
        statement.setEmployee(employee);
        statement.setPaymentType(paymentType);
        statement.setStatus(status);
        statement.setTotalTasksCount(1);
        statement.setBaseSalaryAmount(new BigDecimal("0.00"));
        statement.setPieceworkAmount(new BigDecimal("50.00"));
        statement.setGrossAccruedAmount(new BigDecimal("50.00"));
        statement.setTotalAmount(new BigDecimal("50.00"));

        Invoice invoice = new Invoice();
        invoice.setInvoiceNumber("INV-1");
        InvoicePayment payment = new InvoicePayment();
        payment.setInvoice(invoice);
        payment.setAmount(new BigDecimal("180.00"));
        payment.setPaymentMethod("CASH");
        payment.setPaidAt(start.plusDays(1));

        StockMovementTypeRule writeOffType = new StockMovementTypeRule();
        writeOffType.setName("Списание");
        writeOffType.setDecreasesStock(true);
        Nomenclature nomenclature = new Nomenclature();
        nomenclature.setName("Цирконий");
        nomenclature.setUnit("g");
        StockMovement writeOff = new StockMovement();
        writeOff.setMovementType(writeOffType);
        writeOff.setNomenclature(nomenclature);
        writeOff.setReferenceType("TASK_MATERIAL_FINALIZED");
        writeOff.setReferenceId(task.getId());
        writeOff.setQuantity(new BigDecimal("1.0000"));
        writeOff.setStandardQuantity(new BigDecimal("0.8000"));
        writeOff.setWasteQuantity(new BigDecimal("0.2000"));
        writeOff.setTotalCost(new BigDecimal("30.00"));
        writeOff.setStandardCost(new BigDecimal("24.00"));
        writeOff.setWasteCost(new BigDecimal("6.00"));

        StockMovementTypeRule receiptType = new StockMovementTypeRule();
        receiptType.setName("Приход");
        receiptType.setIncreasesStock(true);
        StockMovement receipt = new StockMovement();
        receipt.setMovementType(receiptType);
        receipt.setNomenclature(nomenclature);
        receipt.setReferenceType("PURCHASE_RECEIPT");
        receipt.setReferenceId(UUID.randomUUID());
        receipt.setQuantity(new BigDecimal("10.0000"));
        receipt.setTotalCost(new BigDecimal("250.00"));

        when(orderTaskRepository.findCompletedTasksByPeriodWithAccountingRelations(start, end)).thenReturn(List.of(task));
        when(salaryStatementRepository.findByPeriod(start, end)).thenReturn(List.of(statement));
        when(invoicePaymentRepository.findActivePaymentsByPeriodWithAccountingRelations(start, end)).thenReturn(List.of(payment));
        when(stockMovementRepository.findAccountingMovementsByPeriod(start, end)).thenReturn(List.of(writeOff, receipt));

        LaboratoryFinancialReportDto report = service.calculateFinancialReport(start, end);

        assertThat(report.totalCompletedTasks()).isEqualTo(1);
        assertThat(report.grossRevenue()).isEqualByComparingTo("200.00");
        assertThat(report.totalDiscounts()).isEqualByComparingTo("20.00");
        assertThat(report.netRevenue()).isEqualByComparingTo("180.00");
        assertThat(report.totalPayroll()).isEqualByComparingTo("50.00");
        assertThat(report.materialCost()).isEqualByComparingTo("30.00");
        assertThat(report.inventoryPurchases()).isEqualByComparingTo("250.00");
        assertThat(report.grossProfit()).isEqualByComparingTo("100.00");
        assertThat(report.marginPercentage()).isEqualByComparingTo("55.56");
        assertThat(report.orderAccounting().lines()).hasSize(1);
        assertThat(report.paymentAccounting().receivedAmount()).isEqualByComparingTo("180.00");
        assertThat(report.salaryAccounting().paidTaskCount()).isEqualTo(1);
        assertThat(report.warehouseAccounting().materialWriteOffCount()).isEqualTo(1);
    }

    @Test
    void zeroNetGivesZeroMargin() {
        ZonedDateTime start = ZonedDateTime.parse("2026-01-01T00:00:00Z");
        ZonedDateTime end = ZonedDateTime.parse("2026-01-31T23:59:59Z");
        when(orderTaskRepository.findCompletedTasksByPeriodWithAccountingRelations(start, end)).thenReturn(List.of());
        when(salaryStatementRepository.findByPeriod(start, end)).thenReturn(List.of());
        when(invoicePaymentRepository.findActivePaymentsByPeriodWithAccountingRelations(start, end)).thenReturn(List.of());
        when(stockMovementRepository.findAccountingMovementsByPeriod(start, end)).thenReturn(List.of());

        LaboratoryFinancialReportDto report = service.calculateFinancialReport(start, end);
        assertThat(report.marginPercentage()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(report.totalCompletedTasks()).isZero();
    }

    @Test
    void rejectsInvertedPeriod() {
        ZonedDateTime start = ZonedDateTime.parse("2026-02-01T00:00:00Z");
        ZonedDateTime end = ZonedDateTime.parse("2026-01-01T00:00:00Z");

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.calculateFinancialReport(start, end))
                .isInstanceOf(FinanceDocumentException.class)
                .hasMessageContaining("Дата начала");
    }
}

package kz.teethtech.crm.domain.finance.dto;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

public record LaboratoryFinancialReportDto(
        ZonedDateTime startDate,
        ZonedDateTime endDate,
        int totalCompletedTasks,
        BigDecimal grossRevenue,      // Валовая выручка (без скидок)
        BigDecimal totalDiscounts,    // Предоставлено скидок клиникам
        BigDecimal netRevenue,        // Фактический доход лаборатории
        BigDecimal totalPayroll,      // Выплачено ЗП мастерам (ФОТ)
        BigDecimal materialCost,      // Себестоимость материалов, потреблённых завершёнными задачами
        BigDecimal inventoryPurchases,// Стоимость принятых закупок (актив, не повторный расход периода)
        BigDecimal grossProfit,       // Прибыль (Доход - ФОТ - себестоимость материалов)
        BigDecimal marginPercentage,  // Рентабельность (%)
        OrderAccountingSummary orderAccounting,
        SalaryAccountingSummary salaryAccounting,
        WarehouseAccountingSummary warehouseAccounting,
        PaymentAccountingSummary paymentAccounting,
        ReconciliationSummary reconciliation
) {
    public record OrderAccountingSummary(
            int completedTaskCount,
            BigDecimal grossAmount,
            BigDecimal discountAmount,
            BigDecimal netWorkAmount,
            List<OrderAccountingLine> lines
    ) {}

    public record OrderAccountingLine(
            UUID taskId,
            UUID orderId,
            String orderNumber,
            String clinicName,
            String patientName,
            String workType,
            UUID technicianId,
            String technicianName,
            int quantity,
            BigDecimal pricePerUnit,
            BigDecimal grossAmount,
            BigDecimal discountPercent,
            BigDecimal discountAmount,
            BigDecimal netAmount,
            BigDecimal salaryEarnedAmount,
            UUID salaryStatementId,
            ZonedDateTime completedAt
    ) {}

    public record SalaryAccountingSummary(
            int statementCount,
            int paidTaskCount,
            BigDecimal baseSalaryAmount,
            BigDecimal pieceworkAmount,
            BigDecimal grossAccruedAmount,
            BigDecimal carryInAmount,
            BigDecimal carryOutAmount,
            BigDecimal totalPaidAmount,
            List<SalaryAccountingLine> lines
    ) {}

    public record SalaryAccountingLine(
            UUID statementId,
            UUID employeeId,
            String employeeName,
            ZonedDateTime startDate,
            ZonedDateTime endDate,
            String paymentType,
            String status,
            BigDecimal baseSalaryAmount,
            BigDecimal pieceworkAmount,
            BigDecimal grossAccruedAmount,
            BigDecimal carryInAmount,
            BigDecimal carryOutAmount,
            BigDecimal totalAmount,
            int totalTasksCount,
            ZonedDateTime paidAt
    ) {}

    public record WarehouseAccountingSummary(
            int materialWriteOffCount,
            BigDecimal materialWriteOffCost,
            BigDecimal materialStandardCost,
            BigDecimal materialWasteCost,
            BigDecimal materialWriteOffQuantity,
            int purchaseReceiptCount,
            BigDecimal purchaseReceiptCost,
            List<WarehouseAccountingLine> lines
    ) {}

    public record WarehouseAccountingLine(
            UUID movementId,
            String movementType,
            String referenceType,
            UUID referenceId,
            UUID nomenclatureId,
            String nomenclatureName,
            String unit,
            BigDecimal quantity,
            BigDecimal standardQuantity,
            BigDecimal wasteQuantity,
            BigDecimal totalCost,
            BigDecimal standardCost,
            BigDecimal wasteCost,
            ZonedDateTime createdAt,
            String reason
    ) {}

    public record PaymentAccountingSummary(
            int paymentCount,
            BigDecimal receivedAmount,
            List<PaymentAccountingLine> lines
    ) {}

    public record PaymentAccountingLine(
            UUID paymentId,
            UUID invoiceId,
            String invoiceNumber,
            UUID orderId,
            String orderNumber,
            UUID clinicId,
            String clinicName,
            BigDecimal amount,
            String paymentMethod,
            ZonedDateTime paidAt,
            String externalReference
    ) {}

    public record ReconciliationSummary(
            boolean balanced,
            BigDecimal netWorkMinusPayments,
            BigDecimal materialCostDifference,
            BigDecimal payrollDifference,
            int completedTasksWithoutSalaryStatement,
            int completedTasksWithoutMaterialWriteOff,
            int stockWriteOffsWithoutCompletedTask,
            int paymentsWithoutOrder,
            List<String> warnings
    ) {}
}

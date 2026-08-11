package kz.teethtech.crm.domain.finance.service;

import kz.teethtech.crm.domain.finance.dto.LaboratoryFinancialReportDto;
import kz.teethtech.crm.domain.finance.entity.InvoicePayment;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.repository.OrderTaskRepository;
import kz.teethtech.crm.domain.finance.entity.SalaryStatement;
import kz.teethtech.crm.domain.finance.exception.FinanceDocumentException;
import kz.teethtech.crm.domain.finance.repository.InvoicePaymentRepository;
import kz.teethtech.crm.domain.finance.repository.SalaryStatementRepository;
import kz.teethtech.crm.domain.warehouse.entity.StockMovement;
import kz.teethtech.crm.domain.warehouse.repository.StockMovementRepository;
import kz.teethtech.crm.domain.warehouse.repository.TaskStageMaterialUsageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LaboratoryFinanceService {

    private final OrderTaskRepository orderTaskRepository;
    private final SalaryStatementRepository salaryStatementRepository;
    private final InvoicePaymentRepository invoicePaymentRepository;
    private final StockMovementRepository stockMovementRepository;
    private final TaskStageMaterialUsageRepository taskStageMaterialUsageRepository;

    @Transactional(readOnly = true)
    public LaboratoryFinancialReportDto calculateFinancialReport(ZonedDateTime startDate, ZonedDateTime endDate) {
        if (startDate.isAfter(endDate)) {
            throw new FinanceDocumentException("Дата начала отчёта не может быть позже даты окончания");
        }

        List<OrderTask> completedTasks = orderTaskRepository.findCompletedTasksByPeriodWithAccountingRelations(startDate, endDate);
        List<LaboratoryFinancialReportDto.OrderAccountingLine> orderLines = completedTasks.stream()
                .map(this::toOrderLine)
                .toList();

        BigDecimal grossRevenue = sum(orderLines, LaboratoryFinancialReportDto.OrderAccountingLine::grossAmount);
        BigDecimal totalDiscounts = sum(orderLines, LaboratoryFinancialReportDto.OrderAccountingLine::discountAmount);
        BigDecimal netWorkAmount = sum(orderLines, LaboratoryFinancialReportDto.OrderAccountingLine::netAmount);

        // Фактический доход признаётся по оплате, а не по выполнению работы или выставлению счёта.
        // Сторнированные платежи в сумму не входят.
        List<InvoicePayment> payments = invoicePaymentRepository.findActivePaymentsByPeriodWithAccountingRelations(startDate, endDate);
        List<LaboratoryFinancialReportDto.PaymentAccountingLine> paymentLines = payments.stream()
                .map(this::toPaymentLine)
                .toList();
        BigDecimal netRevenue = sum(paymentLines, LaboratoryFinancialReportDto.PaymentAccountingLine::amount);

        // 2. Считаем затраты на зарплату мастеров за этот же период
        List<SalaryStatement> statements = salaryStatementRepository.findByPeriod(startDate, endDate);
        List<LaboratoryFinancialReportDto.SalaryAccountingLine> salaryLines = statements.stream()
                .map(this::toSalaryLine)
                .toList();
        BigDecimal totalPayroll = sum(salaryLines, LaboratoryFinancialReportDto.SalaryAccountingLine::totalAmount);

        // Себестоимость признаётся в момент завершения заказа и складского списания.
        List<StockMovement> stockMovements = stockMovementRepository.findAccountingMovementsByPeriod(startDate, endDate);
        List<LaboratoryFinancialReportDto.WarehouseAccountingLine> warehouseLines = stockMovements.stream()
                .map(this::toWarehouseLine)
                .toList();
        List<LaboratoryFinancialReportDto.WarehouseAccountingLine> writeOffLines = warehouseLines.stream()
                .filter(this::isOrderMaterialWriteOff)
                .toList();
        List<LaboratoryFinancialReportDto.WarehouseAccountingLine> purchaseLines = warehouseLines.stream()
                .filter(line -> "PURCHASE_RECEIPT".equals(line.referenceType()))
                .toList();
        BigDecimal materialCost = sum(writeOffLines, LaboratoryFinancialReportDto.WarehouseAccountingLine::totalCost);
        // Приёмка закупки увеличивает запас (актив), но не признаётся расходом повторно.
        // В прибыль материал входит только позже, при фактическом списании в производство.
        BigDecimal inventoryPurchases = sum(purchaseLines, LaboratoryFinancialReportDto.WarehouseAccountingLine::totalCost);

        // Структуру API не меняем: grossProfit теперь является корректной прибылью
        // после прямых материальных затрат и ФОТ.
        BigDecimal grossProfit = netRevenue.subtract(totalPayroll).subtract(materialCost);

        // 4. Расчет маржинальности в %
        BigDecimal marginPercentage = BigDecimal.ZERO;
        if (netRevenue.compareTo(BigDecimal.ZERO) > 0) {
            marginPercentage = grossProfit.multiply(BigDecimal.valueOf(100))
                    .divide(netRevenue, 2, RoundingMode.HALF_UP);
        }

        LaboratoryFinancialReportDto.OrderAccountingSummary orderAccounting =
                new LaboratoryFinancialReportDto.OrderAccountingSummary(
                        orderLines.size(), grossRevenue, totalDiscounts, netWorkAmount, orderLines);
        LaboratoryFinancialReportDto.SalaryAccountingSummary salaryAccounting =
                new LaboratoryFinancialReportDto.SalaryAccountingSummary(
                        salaryLines.size(),
                        salaryLines.stream().mapToInt(LaboratoryFinancialReportDto.SalaryAccountingLine::totalTasksCount).sum(),
                        sum(salaryLines, LaboratoryFinancialReportDto.SalaryAccountingLine::baseSalaryAmount),
                        sum(salaryLines, LaboratoryFinancialReportDto.SalaryAccountingLine::pieceworkAmount),
                        sum(salaryLines, LaboratoryFinancialReportDto.SalaryAccountingLine::grossAccruedAmount),
                        sum(salaryLines, LaboratoryFinancialReportDto.SalaryAccountingLine::carryInAmount),
                        sum(salaryLines, LaboratoryFinancialReportDto.SalaryAccountingLine::carryOutAmount),
                        totalPayroll,
                        salaryLines);
        LaboratoryFinancialReportDto.WarehouseAccountingSummary warehouseAccounting =
                new LaboratoryFinancialReportDto.WarehouseAccountingSummary(
                        writeOffLines.size(),
                        materialCost,
                        sum(writeOffLines, LaboratoryFinancialReportDto.WarehouseAccountingLine::standardCost),
                        sum(writeOffLines, LaboratoryFinancialReportDto.WarehouseAccountingLine::wasteCost),
                        sum(writeOffLines, LaboratoryFinancialReportDto.WarehouseAccountingLine::quantity),
                        purchaseLines.size(),
                        inventoryPurchases,
                        warehouseLines);
        LaboratoryFinancialReportDto.PaymentAccountingSummary paymentAccounting =
                new LaboratoryFinancialReportDto.PaymentAccountingSummary(
                        paymentLines.size(), netRevenue, paymentLines);
        LaboratoryFinancialReportDto.ReconciliationSummary reconciliation = reconcile(
                orderLines, salaryLines, writeOffLines, paymentLines,
                netWorkAmount, netRevenue, materialCost, totalPayroll);

        return new LaboratoryFinancialReportDto(
                startDate,
                endDate,
                completedTasks.size(),
                grossRevenue,
                totalDiscounts,
                netRevenue,
                totalPayroll,
                materialCost,
                inventoryPurchases,
                grossProfit,
                marginPercentage,
                orderAccounting,
                salaryAccounting,
                warehouseAccounting,
                paymentAccounting,
                reconciliation
        );
    }

    private LaboratoryFinancialReportDto.OrderAccountingLine toOrderLine(OrderTask task) {
        int quantity = task.getQuantity() != null ? task.getQuantity() : 0;
        BigDecimal pricePerUnit = amount(task.getPricePerUnit());
        BigDecimal gross = pricePerUnit.multiply(BigDecimal.valueOf(quantity));
        BigDecimal discountPercent = amount(task.getDiscountPercent());
        BigDecimal discount = gross.multiply(discountPercent)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal net = gross.subtract(discount);

        var order = task.getOrder();
        var patient = order != null ? order.getPatientCard() : null;
        var clinic = patient != null ? patient.getClinic() : null;
        var technician = task.getDentalTechnician();

        return new LaboratoryFinancialReportDto.OrderAccountingLine(
                task.getId(),
                order != null ? order.getId() : null,
                order != null ? order.getOrderNumber() : null,
                clinic != null ? clinic.getName() : null,
                patient != null ? patient.getFullName() : null,
                task.getWorkType() != null ? task.getWorkType().getName() : null,
                technician != null ? technician.getId() : null,
                technician != null ? technician.getName() : null,
                quantity,
                pricePerUnit,
                gross,
                discountPercent,
                discount,
                net,
                amount(task.getSalaryEarnedAmount()),
                task.getSalaryStatement() != null ? task.getSalaryStatement().getId() : null,
                task.getUpdatedAt()
        );
    }

    private LaboratoryFinancialReportDto.SalaryAccountingLine toSalaryLine(SalaryStatement statement) {
        return new LaboratoryFinancialReportDto.SalaryAccountingLine(
                statement.getId(),
                statement.getEmployee() != null ? statement.getEmployee().getId() : null,
                statement.getEmployee() != null ? statement.getEmployee().getName() : null,
                statement.getStartDate(),
                statement.getEndDate(),
                statement.getPaymentType() != null ? statement.getPaymentType().getName() : null,
                statement.getStatus() != null ? statement.getStatus().getName() : null,
                amount(statement.getBaseSalaryAmount()),
                amount(statement.getPieceworkAmount()),
                amount(statement.getGrossAccruedAmount()),
                amount(statement.getCarryInAmount()),
                amount(statement.getCarryOutAmount()),
                amount(statement.getTotalAmount()),
                statement.getTotalTasksCount() != null ? statement.getTotalTasksCount() : 0,
                statement.getPaidAt()
        );
    }

    private LaboratoryFinancialReportDto.WarehouseAccountingLine toWarehouseLine(StockMovement movement) {
        var nomenclature = movement.getNomenclature();
        var movementType = movement.getMovementType();
        return new LaboratoryFinancialReportDto.WarehouseAccountingLine(
                movement.getId(),
                movementType != null ? movementType.getName() : null,
                movement.getReferenceType(),
                movement.getReferenceId(),
                nomenclature != null ? nomenclature.getId() : null,
                nomenclature != null ? nomenclature.getName() : null,
                nomenclature != null ? nomenclature.getUnit() : null,
                amount(movement.getQuantity()),
                amount(movement.getStandardQuantity()),
                amount(movement.getWasteQuantity()),
                amount(movement.getTotalCost()),
                amount(movement.getStandardCost()),
                amount(movement.getWasteCost()),
                movement.getCreatedAt(),
                movement.getReason()
        );
    }

    private LaboratoryFinancialReportDto.PaymentAccountingLine toPaymentLine(InvoicePayment payment) {
        var invoice = payment.getInvoice();
        var order = invoice != null ? invoice.getOrder() : null;
        var clinic = invoice != null ? invoice.getClinic() : null;
        return new LaboratoryFinancialReportDto.PaymentAccountingLine(
                payment.getId(),
                invoice != null ? invoice.getId() : null,
                invoice != null ? invoice.getInvoiceNumber() : null,
                order != null ? order.getId() : null,
                order != null ? order.getOrderNumber() : null,
                clinic != null ? clinic.getId() : null,
                clinic != null ? clinic.getName() : null,
                amount(payment.getAmount()),
                payment.getPaymentMethod(),
                payment.getPaidAt(),
                payment.getExternalReference()
        );
    }

    private LaboratoryFinancialReportDto.ReconciliationSummary reconcile(
            List<LaboratoryFinancialReportDto.OrderAccountingLine> orderLines,
            List<LaboratoryFinancialReportDto.SalaryAccountingLine> salaryLines,
            List<LaboratoryFinancialReportDto.WarehouseAccountingLine> writeOffLines,
            List<LaboratoryFinancialReportDto.PaymentAccountingLine> paymentLines,
            BigDecimal netWorkAmount,
            BigDecimal netRevenue,
            BigDecimal materialCost,
            BigDecimal totalPayroll
    ) {
        Set<UUID> completedTaskIds = new HashSet<>();
        int completedTasksWithoutSalary = 0;
        for (var line : orderLines) {
            completedTaskIds.add(line.taskId());
            if (line.salaryStatementId() == null) {
                completedTasksWithoutSalary++;
            }
        }

        Set<UUID> tasksWithWriteOff = resolveWriteOffTaskIds(writeOffLines);
        int completedTasksWithoutMaterialWriteOff = (int) completedTaskIds.stream()
                .filter(taskId -> !tasksWithWriteOff.contains(taskId))
                .count();
        int stockWriteOffsWithoutCompletedTask = (int) tasksWithWriteOff.stream()
                .filter(taskId -> !completedTaskIds.contains(taskId))
                .count();
        int paymentsWithoutOrder = (int) paymentLines.stream()
                .filter(line -> line.orderId() == null)
                .count();

        BigDecimal materialLineTotal = sum(writeOffLines, LaboratoryFinancialReportDto.WarehouseAccountingLine::totalCost);
        BigDecimal salaryLineTotal = sum(salaryLines, LaboratoryFinancialReportDto.SalaryAccountingLine::totalAmount);
        BigDecimal materialCostDifference = materialCost.subtract(materialLineTotal);
        BigDecimal payrollDifference = totalPayroll.subtract(salaryLineTotal);
        BigDecimal netWorkMinusPayments = netWorkAmount.subtract(netRevenue);

        List<String> warnings = new ArrayList<>();
        if (netWorkMinusPayments.signum() != 0) {
            warnings.add("Сумма выполненных работ за период отличается от фактически полученных платежей");
        }
        if (completedTasksWithoutSalary > 0) {
            warnings.add("Есть завершённые задачи без привязки к зарплатной ведомости");
        }
        if (completedTasksWithoutMaterialWriteOff > 0) {
            warnings.add("Есть завершённые задачи без складского списания материалов");
        }
        if (stockWriteOffsWithoutCompletedTask > 0) {
            warnings.add("Есть складские списания, не найденные среди завершённых задач периода");
        }
        if (paymentsWithoutOrder > 0) {
            warnings.add("Есть платежи по счетам без привязки к ордеру");
        }

        boolean balanced = warnings.isEmpty()
                && materialCostDifference.signum() == 0
                && payrollDifference.signum() == 0;
        return new LaboratoryFinancialReportDto.ReconciliationSummary(
                balanced,
                netWorkMinusPayments,
                materialCostDifference,
                payrollDifference,
                completedTasksWithoutSalary,
                completedTasksWithoutMaterialWriteOff,
                stockWriteOffsWithoutCompletedTask,
                paymentsWithoutOrder,
                warnings
        );
    }

    private Set<UUID> resolveWriteOffTaskIds(List<LaboratoryFinancialReportDto.WarehouseAccountingLine> writeOffLines) {
        Set<UUID> taskIds = new HashSet<>();
        Set<UUID> stageUsageIds = new HashSet<>();
        for (var line : writeOffLines) {
            if ("TASK_MATERIAL_FINALIZED".equals(line.referenceType()) && line.referenceId() != null) {
                taskIds.add(line.referenceId());
            } else if ("ORDER_STAGE_USAGE".equals(line.referenceType()) && line.referenceId() != null) {
                stageUsageIds.add(line.referenceId());
            }
        }
        if (!stageUsageIds.isEmpty()) {
            Map<UUID, UUID> usageToTask = new HashMap<>();
            taskStageMaterialUsageRepository.findByIdInWithTask(stageUsageIds)
                    .forEach(usage -> usageToTask.put(usage.getId(), usage.getOrderTask().getId()));
            stageUsageIds.stream()
                    .map(usageToTask::get)
                    .filter(java.util.Objects::nonNull)
                    .forEach(taskIds::add);
        }
        return taskIds;
    }

    private boolean isOrderMaterialWriteOff(LaboratoryFinancialReportDto.WarehouseAccountingLine line) {
        return List.of("ORDER_COMPLETED", "ORDER_STAGE_USAGE", "TASK_MATERIAL_FINALIZED").contains(line.referenceType());
    }

    private BigDecimal amount(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private <T> BigDecimal sum(Collection<T> items, java.util.function.Function<T, BigDecimal> extractor) {
        return items.stream()
                .map(extractor)
                .map(this::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}

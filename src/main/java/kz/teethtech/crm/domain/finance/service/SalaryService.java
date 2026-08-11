package kz.teethtech.crm.domain.finance.service;

import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.identity.repository.UserRepository;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.repository.OrderTaskRepository;
import kz.teethtech.crm.domain.finance.dto.*;
import kz.teethtech.crm.domain.finance.entity.SalaryConfig;
import kz.teethtech.crm.domain.finance.entity.SalaryStatement;
import kz.teethtech.crm.domain.finance.exception.SalaryConfigNotFoundException;
import kz.teethtech.crm.domain.finance.repository.SalaryConfigRepository;
import kz.teethtech.crm.domain.finance.repository.SalaryPaymentTypeRuleRepository;
import kz.teethtech.crm.domain.finance.repository.SalaryStatementRepository;
import kz.teethtech.crm.domain.finance.repository.SalaryStatementStatusRuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SalaryService {

    private final SalaryConfigRepository salaryConfigRepository;
    private final SalaryStatementRepository salaryStatementRepository;
    private final OrderTaskRepository orderTaskRepository;
    private final UserRepository userRepository;
    private final SalaryPaymentTypeRuleRepository paymentTypeRuleRepository;
    private final SalaryStatementStatusRuleRepository statementStatusRuleRepository;

    /**
     * Сохранение или обновление условий оплаты труда сотрудника (оклад / процент).
     */
    @Transactional
    public SalaryConfigDto saveOrUpdateConfig(SalaryConfigDto dto) {
        User user = userRepository.findById(dto.userId())
                .orElseThrow(() -> new IllegalArgumentException("Сотрудник не найден с ID: " + dto.userId()));

        SalaryConfig config = salaryConfigRepository.findByUserIdWithUser(dto.userId())
                .orElseGet(() -> {
                    SalaryConfig newConfig = new SalaryConfig();
                    newConfig.setUser(user);
                    return newConfig;
                });

        var paymentType = paymentTypeRuleRepository.findById(normalizeCode(dto.paymentTypeCode()))
                .filter(rule -> rule.isActive())
                .orElseThrow(() -> new IllegalArgumentException("Активный тип оплаты не найден: " + dto.paymentTypeCode()));
        config.setPaymentType(paymentType);
        config.setBaseSalary(dto.baseSalary() != null ? dto.baseSalary() : BigDecimal.ZERO);
        config.setCommissionPercent(dto.commissionPercent() != null ? dto.commissionPercent() : BigDecimal.ZERO);

        SalaryConfig saved = salaryConfigRepository.save(config);
        return new SalaryConfigDto(
                saved.getUser().getId(),
                saved.getPaymentType().getCode(),
                saved.getBaseSalary(),
                saved.getCommissionPercent()
        );
    }

    public List<EmployeeLookupDto> getAllEmployees() {
        return userRepository.findAll().stream()
                .map(user -> new EmployeeLookupDto(
                        user.getId(),
                        user.getName(),
                        user.getEmail()
                ))
                .toList();
    }

    /**
     * Получение текущих настроек зарплаты сотрудника по его ID.
     */
    @Transactional(readOnly = true)
    public SalaryConfigDto getConfigByUserId(UUID userId) {
        SalaryConfig config = salaryConfigRepository.findByUserIdWithUser(userId)
                .orElseThrow(() -> new SalaryConfigNotFoundException(userId));

        return new SalaryConfigDto(
                config.getUser().getId(),
                config.getPaymentType().getCode(),
                config.getBaseSalary(),
                config.getCommissionPercent()
        );
    }

    /**
     * Формирование зарплатной ведомости за указанный период.
     */
    @Transactional
    public SalaryReportResponseDto createSalaryStatement(SalaryCalculateRequestDto request) {
        User employee = userRepository.findById(request.employeeId())
                .orElseThrow(() -> new IllegalArgumentException("Сотрудник не найден с ID: " + request.employeeId()));

        SalaryConfig config = salaryConfigRepository.findByUserIdWithUser(request.employeeId())
                .orElseThrow(() -> new IllegalStateException("У сотрудника не настроена схема оплаты зарплаты!"));
        if (!config.getPaymentType().isActive()) {
            throw new IllegalStateException("Схема оплаты сотрудника отключена в финансовых настройках");
        }

        List<OrderTask> unpaidTasks = orderTaskRepository.findUnpaidCompletedTasksByEmployeeAndPeriod(
                request.employeeId(), request.startDate(), request.endDate()
        );

        BigDecimal baseSalaryAmount = BigDecimal.ZERO;
        BigDecimal pieceworkAmount = BigDecimal.ZERO;
        List<SalaryTaskDetailDto> taskDetails = new ArrayList<>();

        // 1. Фиксированный оклад (при FIXED или HYBRID)
        if (config.getPaymentType().isIncludesBaseSalary()) {
            baseSalaryAmount = config.getBaseSalary() != null ? config.getBaseSalary() : BigDecimal.ZERO;
        }

        // 2. Сдельная часть (при PIECEWORK или HYBRID)
        if (config.getPaymentType().isIncludesPiecework()) {
            BigDecimal commission = config.getCommissionPercent() != null ? config.getCommissionPercent() : BigDecimal.ZERO;

            for (OrderTask task : unpaidTasks) {
                int quantity = task.getQuantity() != null ? task.getQuantity() : 0;
                BigDecimal qtyBigDecimal = BigDecimal.valueOf(quantity);

                // Базовая цена работы по прайсу лаборатории (БЕЗ УЧЕТА СКИДКИ КЛИНИКЕ)
                BigDecimal pricePerUnit = task.getPricePerUnit() != null ? task.getPricePerUnit() : BigDecimal.ZERO;
                BigDecimal grossTotal = pricePerUnit.multiply(qtyBigDecimal);

                // Расчет честного процента мастера от базового прайса
                BigDecimal earnedForTask = grossTotal.multiply(commission)
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

                pieceworkAmount = pieceworkAmount.add(earnedForTask);

                taskDetails.add(new SalaryTaskDetailDto(
                        task.getId(),
                        task.getOrder() != null ? task.getOrder().getOrderNumber() : "N/A",
                        task.getWorkType() != null ? task.getWorkType().getName() : "N/A",
                        quantity,
                        grossTotal,
                        earnedForTask,
                        task.getUpdatedAt()
                ));
            }
        }

        BigDecimal totalAmount = baseSalaryAmount.add(pieceworkAmount);

        // 3. Сохранение ведомости
        SalaryStatement statement = new SalaryStatement();
        statement.setEmployee(employee);
        statement.setStartDate(request.startDate());
        statement.setEndDate(request.endDate());
        statement.setPaymentType(config.getPaymentType());
        statement.setBaseSalaryAmount(baseSalaryAmount);
        statement.setPieceworkAmount(pieceworkAmount);
        statement.setTotalAmount(totalAmount);
        statement.setTotalTasksCount(unpaidTasks.size());
        statement.setStatus(statementStatusRuleRepository.findByInitialTrueAndActiveTrue()
                .orElseThrow(() -> new IllegalStateException("В БД не настроен активный начальный статус ведомости")));
        statement.setComment(request.comment());

        SalaryStatement savedStatement = salaryStatementRepository.save(statement);

        // Привязываем задачи к ведомости, чтобы защитить от повторного расчета
        for (OrderTask task : unpaidTasks) {
            task.setSalaryStatement(savedStatement);
            task.setSalaryEarnedAmount(config.getPaymentType().isIncludesPiecework()
                    ? calculateEarnedAmount(task, config.getCommissionPercent())
                    : BigDecimal.ZERO);
        }

        String employeeFullName = employee.getName() != null && !employee.getName().isBlank()
                ? employee.getName()
                : employee.getEmail();

        return new SalaryReportResponseDto(
                savedStatement.getId(),
                employee.getId(),
                employeeFullName,
                savedStatement.getPaymentType().getCode(),
                savedStatement.getStatus().getCode(),
                savedStatement.getStartDate(),
                savedStatement.getEndDate(),
                baseSalaryAmount,
                pieceworkAmount,
                totalAmount,
                unpaidTasks.size(),
                taskDetails
        );
    }

    /**
     * Подтверждение выплаты по ведомости (перевод статуса в PAID).
     */
    @Transactional
    public void confirmPayment(UUID statementId) {
        SalaryStatement statement = salaryStatementRepository.findByIdWithEmployee(statementId)
                .orElseThrow(() -> new IllegalArgumentException("Ведомость не найдена: " + statementId));

        if (statement.getStatus().isMarksPaid()) {
            throw new IllegalStateException("Эта ведомость уже оплачена!");
        }

        statement.setStatus(statementStatusRuleRepository.findByMarksPaidTrueAndActiveTrue()
                .orElseThrow(() -> new IllegalStateException("В БД не настроен активный статус фактической выплаты")));
        statement.setPaidAt(ZonedDateTime.now());
        salaryStatementRepository.save(statement);
    }

    @Transactional
    public void deleteStatement(UUID statementId) {
        SalaryStatement statement = salaryStatementRepository.findById(statementId)
                .orElseThrow(() -> new IllegalArgumentException("Ведомость не найдена"));

        if (!statement.getStatus().isDeletable()) {
            throw new IllegalStateException("Текущий статус ведомости запрещает удаление");
        }

        // Освобождаем задачи для повторного расчета
        orderTaskRepository.releaseTasksFromStatement(statementId);
        salaryStatementRepository.delete(statement);
    }

    @Transactional(readOnly = true)
    public List<SalaryReportResponseDto> getHistory(ZonedDateTime start, ZonedDateTime end) {
        return salaryStatementRepository.findByPeriodWithEmployee(start, end).stream()
                .map(this::mapToDto) // Метод маппинга
                .toList();
    }

    private SalaryReportResponseDto mapToDto(SalaryStatement statement) {
        User employee = statement.getEmployee();

        // Формируем ФИО (как в вашем методе создания ведомости)
        String employeeFullName = (employee.getName() != null && !employee.getName().isBlank())
                ? employee.getName()
                : employee.getEmail();

        return new SalaryReportResponseDto(
                statement.getId(),
                employee.getId(),
                employeeFullName,
                statement.getPaymentType().getCode(),
                statement.getStatus().getCode(),
                statement.getStartDate(),
                statement.getEndDate(),
                statement.getBaseSalaryAmount(),
                statement.getPieceworkAmount(),
                statement.getTotalAmount(),
                statement.getTotalTasksCount(),
                // Для истории обычно список задач (SalaryTaskDetailDto) не требуется
                // либо требует отдельного запроса. Если нужно, передаем пустой список:
                List.of()
        );
    }

    @Transactional(readOnly = true)
    public List<SalaryTaskDetailDto> getTaskDetailsByStatementId(UUID statementId) {
        // Проверяем существование ведомости
        if (!salaryStatementRepository.existsById(statementId)) {
            throw new IllegalArgumentException("Ведомость не найдена: " + statementId);
        }

        // Получаем задачи, привязанные к этой ведомости
        return orderTaskRepository.findBySalaryStatementId(statementId).stream()
                .map(task -> new SalaryTaskDetailDto(
                        task.getId(),
                        task.getOrder() != null ? task.getOrder().getOrderNumber() : "N/A",
                        task.getWorkType() != null ? task.getWorkType().getName() : "N/A",
                        task.getQuantity() != null ? task.getQuantity() : 0,
                        // Расчет grossTotal для конкретной задачи
                        task.getPricePerUnit().multiply(BigDecimal.valueOf(task.getQuantity() != null ? task.getQuantity() : 0)),
                        // Здесь нужно рассчитать earnedAmount на лету,
                        // либо хранить его в OrderTask, если он фиксируется при расчете
                        task.getSalaryEarnedAmount() != null ? task.getSalaryEarnedAmount() : BigDecimal.ZERO,
                        task.getUpdatedAt()
                ))
                .toList();
    }

    private BigDecimal calculateEarnedAmount(OrderTask task, BigDecimal configuredCommission) {
        BigDecimal commission = configuredCommission != null
                ? configuredCommission
                : BigDecimal.ZERO;

        BigDecimal price = task.getPricePerUnit() != null ? task.getPricePerUnit() : BigDecimal.ZERO;
        BigDecimal quantity = BigDecimal.valueOf(task.getQuantity() != null ? task.getQuantity() : 0);
        BigDecimal grossTotal = price.multiply(quantity);

        return grossTotal.multiply(commission)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    private String normalizeCode(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Код типа оплаты обязателен");
        }
        return value.trim().toUpperCase(java.util.Locale.ROOT).replaceAll("[^A-Z0-9]+", "_");
    }
}

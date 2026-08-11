package kz.teethtech.crm.domain.finance.service;

import kz.teethtech.crm.domain.dictionary.repository.WorkTypeRepository;
import kz.teethtech.crm.domain.finance.dto.FlexibleSalaryDtos.*;
import kz.teethtech.crm.domain.finance.entity.*;
import kz.teethtech.crm.domain.finance.exception.SalaryPlanNotFoundException;
import kz.teethtech.crm.domain.finance.repository.*;
import kz.teethtech.crm.domain.identity.repository.UserRepository;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.repository.OrderTaskRepository;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.domain.workflow.repository.OrderStatusRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
public class FlexibleSalaryService {
    private static final Set<String> TREATMENTS = Set.of(
            "INCLUDED_IN_BASE", "PAID_EXTRA", "NOT_PAYABLE", "REQUIRES_REVIEW");
    private static final Set<String> CALCULATIONS = Set.of(
            "ONCE_PER_STAGE", "TASK_QUANTITY", "TEETH_COUNT", "PERCENT_OF_TASK");
    private static final Set<String> CAP_MODES = Set.of("TOTAL", "VARIABLE_ONLY");

    private final SalaryPlanRepository plans;
    private final SalaryStageRuleRepository rules;
    private final SalaryAccrualRepository accruals;
    private final SalaryStatementRepository statements;
    private final SalaryPaymentTypeRuleRepository paymentTypes;
    private final SalaryStatementStatusRuleRepository statementStatuses;
    private final UserRepository users;
    private final WorkTypeRepository workTypes;
    private final OrderStatusRepository statuses;
    private final OrderTaskRepository tasks;

    @Transactional
    public PlanResponse savePlan(PlanRequest request) {
        validateDates(request.effectiveFrom(), request.effectiveTo());
        String capMode = code(request.capMode());
        require(CAP_MODES, capMode, "режим лимита");
        SalaryPlan plan = plans.findByUserIdAndDeletedAtIsNull(request.userId()).orElseGet(SalaryPlan::new);
        plan.setUser(users.findById(request.userId())
                .orElseThrow(() -> new IllegalArgumentException("Сотрудник не найден: " + request.userId())));
        plan.setName(request.name().trim());
        plan.setBaseSalary(request.baseSalary());
        plan.setMonthlyCap(request.monthlyCap());
        plan.setCapMode(capMode);
        plan.setCarryForward(request.carryForward());
        plan.setEffectiveFrom(request.effectiveFrom());
        plan.setEffectiveTo(request.effectiveTo());
        plan.setActive(request.active());
        return map(plans.save(plan));
    }

    @Transactional(readOnly = true)
    public PlanResponse getPlan(UUID userId) {
        return map(plans.findByUserIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new SalaryPlanNotFoundException(userId)));
    }

    @Transactional
    public RuleResponse addRule(UUID planId, RuleRequest request) {
        validateDates(request.effectiveFrom(), request.effectiveTo());
        String treatment = code(request.treatment());
        String calculation = code(request.calculationType());
        require(TREATMENTS, treatment, "режим оплаты");
        require(CALCULATIONS, calculation, "метод расчёта");
        if ("PAID_EXTRA".equals(treatment) && request.rate().signum() == 0) {
            throw new IllegalArgumentException("Для дополнительной оплаты ставка должна быть больше нуля");
        }
        SalaryStageRule rule = new SalaryStageRule();
        rule.setPlan(plans.findById(planId)
                .orElseThrow(() -> new IllegalArgumentException("План зарплаты не найден")));
        applyRule(rule, request, treatment, calculation);
        return map(rules.save(rule));
    }

    private void applyRule(SalaryStageRule rule, RuleRequest request, String treatment, String calculation) {
        rule.setName(request.name() == null || request.name().isBlank() ? treatment : request.name().trim());
        rule.setWorkType(request.workTypeId() == null ? null : workTypes.findById(request.workTypeId())
                .orElseThrow(() -> new IllegalArgumentException("Вид работы не найден")));
        rule.setStatus(request.statusId() == null ? null : statuses.findById(request.statusId())
                .orElseThrow(() -> new IllegalArgumentException("Этап не найден")));
        rule.setTreatment(treatment);
        rule.setCalculationType(calculation);
        rule.setRate(request.rate());
        rule.setPriority(request.priority());
        rule.setEffectiveFrom(request.effectiveFrom());
        rule.setEffectiveTo(request.effectiveTo());
        rule.setActive(request.active());
    }

    @Transactional
    public RuleResponse updateRule(UUID ruleId, RuleRequest request) {
        SalaryStageRule existing = rules.findById(ruleId)
                .orElseThrow(() -> new IllegalArgumentException("Правило зарплаты не найдено"));
        validateDates(request.effectiveFrom(), request.effectiveTo());
        String treatment = code(request.treatment());
        String calculation = code(request.calculationType());
        require(TREATMENTS, treatment, "режим оплаты");
        require(CALCULATIONS, calculation, "метод расчёта");
        if ("PAID_EXTRA".equals(treatment) && request.rate().signum() == 0) {
            throw new IllegalArgumentException("Для дополнительной оплаты ставка должна быть больше нуля");
        }
        applyRule(existing, request, treatment, calculation);
        return map(rules.save(existing));
    }

    @Transactional
    public void deleteRule(UUID ruleId) {
        SalaryStageRule rule = rules.findById(ruleId)
                .orElseThrow(() -> new IllegalArgumentException("Правило зарплаты не найдено"));
        rule.setDeletedAt(OffsetDateTime.now());
    }

    @Transactional
    public void recordCompletedStage(UUID taskId, String completedStatusCode, String nextStatusCode,
                                     UUID employeeId, String comment) {
        LocalDate today = LocalDate.now();
        SalaryPlan plan = plans.findEffective(employeeId, today).orElse(null);
        if (plan == null) return;
        OrderTask task = tasks.findById(taskId).orElse(null);
        OrderStatus status = statuses.findByCode(completedStatusCode).orElse(null);
        OrderStatus nextStatus = statuses.findByCode(nextStatusCode).orElse(null);
        if (task == null || status == null || nextStatus == null) return;
        if (nextStatus.getSortOrder() != null && status.getSortOrder() != null
                && nextStatus.getSortOrder() <= status.getSortOrder()) return;
        SalaryStageRule rule = resolve(plan, task, status, today);
        if (rule == null) return;

        BigDecimal quantity = quantity(rule.getCalculationType(), task);
        BigDecimal amount = calculate(rule, task, quantity);
        if (!"PAID_EXTRA".equals(rule.getTreatment()) && !"REQUIRES_REVIEW".equals(rule.getTreatment())) {
            amount = BigDecimal.ZERO;
        }
        SalaryAccrual accrual = new SalaryAccrual();
        accrual.setEmployee(users.findById(employeeId)
                .orElseThrow(() -> new IllegalArgumentException("Сотрудник не найден")));
        accrual.setOrderTask(task);
        accrual.setStatus(status);
        accrual.setRule(rule);
        accrual.setTreatment(rule.getTreatment());
        accrual.setCalculationType(rule.getCalculationType());
        accrual.setQuantity(quantity);
        accrual.setRate(rule.getRate());
        accrual.setAmount(amount);
        accrual.setEarnedAt(ZonedDateTime.now());
        accrual.setComment(comment);
        accruals.save(accrual);
    }

    @Transactional(readOnly = true)
    public CalculationResponse calculate(UUID employeeId, ZonedDateTime start, ZonedDateTime end) {
        if (end.isBefore(start)) throw new IllegalArgumentException("Конец периода раньше начала");
        SalaryPlan plan = plans.findEffective(employeeId, start.toLocalDate())
                .orElseThrow(() -> new SalaryPlanNotFoundException(employeeId));
        List<SalaryAccrual> items = accruals.findForEmployeePeriod(employeeId, start, end);
        return calculate(plan, employeeId, start, end, items);
    }

    @Transactional
    public StatementResponse createStatement(CreateStatementRequest request) {
        if (request.end().isBefore(request.start())) throw new IllegalArgumentException("Конец периода раньше начала");
        if (statements.existsOverlapping(request.employeeId(), request.start(), request.end())) {
            throw new IllegalStateException("У сотрудника уже существует ведомость с пересекающимся периодом");
        }
        SalaryPlan plan = plans.findEffective(request.employeeId(), request.start().toLocalDate())
                .orElseThrow(() -> new SalaryPlanNotFoundException(request.employeeId()));
        List<SalaryAccrual> items = accruals.findUnassignedForEmployeePeriod(
                request.employeeId(), request.start(), request.end());
        CalculationResponse calculation = calculate(plan, request.employeeId(), request.start(), request.end(), items);

        SalaryStatement statement = new SalaryStatement();
        statement.setEmployee(users.findById(request.employeeId())
                .orElseThrow(() -> new IllegalArgumentException("Сотрудник не найден")));
        statement.setStartDate(request.start());
        statement.setEndDate(request.end());
        statement.setPlan(plan);
        statement.setPaymentType(paymentTypes.findById(
                        calculation.extraAccrued().signum() > 0 ? "HYBRID" : "FIXED")
                .orElseThrow(() -> new IllegalStateException("Не настроен системный тип зарплаты")));
        statement.setBaseSalaryAmount(calculation.baseSalary());
        statement.setPieceworkAmount(calculation.extraAccrued());
        statement.setGrossAccruedAmount(calculation.grossAccrued());
        statement.setCarryInAmount(calculation.carryIn());
        statement.setCarryOutAmount(calculation.carryOut());
        statement.setMonthlyCapSnapshot(calculation.monthlyCap());
        statement.setTotalAmount(calculation.payable());
        statement.setTotalTasksCount((int) items.stream().map(a -> a.getOrderTask().getId()).distinct().count());
        statement.setStatus(statementStatuses.findByInitialTrueAndActiveTrue()
                .orElseThrow(() -> new IllegalStateException("Не настроен начальный статус ведомости")));
        statement.setComment(request.comment());
        SalaryStatement saved = statements.save(statement);
        items.forEach(a -> a.setSalaryStatement(saved));
        accruals.saveAll(items);
        return new StatementResponse(saved.getId(), saved.getStatus().getCode(), calculation);
    }

    private CalculationResponse calculate(SalaryPlan plan, UUID employeeId, ZonedDateTime start,
                                          ZonedDateTime end, List<SalaryAccrual> items) {
        BigDecimal extra = items.stream()
                .filter(a -> "PAID_EXTRA".equals(a.getTreatment()))
                .map(SalaryAccrual::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal gross = plan.getBaseSalary().add(extra);
        BigDecimal carryIn = statements.findPaidBefore(employeeId, start, PageRequest.of(0, 1)).stream()
                .findFirst().map(SalaryStatement::getCarryOutAmount).orElse(BigDecimal.ZERO);
        BigDecimal available = gross.add(carryIn);
        BigDecimal payable = applyCap(plan, available, extra);
        BigDecimal carryOut = plan.isCarryForward() ? available.subtract(payable) : BigDecimal.ZERO;
        return new CalculationResponse(employeeId, start, end, plan.getBaseSalary(), extra, gross,
                carryIn, available, plan.getMonthlyCap(), payable, carryOut,
                items.stream().map(this::map).toList());
    }

    private SalaryStageRule resolve(SalaryPlan plan, OrderTask task, OrderStatus status, LocalDate date) {
        return rules.findAllByPlanIdAndDeletedAtIsNullOrderByPriorityDesc(plan.getId()).stream()
                .filter(SalaryStageRule::isActive)
                .filter(r -> !date.isBefore(r.getEffectiveFrom())
                        && (r.getEffectiveTo() == null || !date.isAfter(r.getEffectiveTo())))
                .filter(r -> r.getStatus() == null || r.getStatus().getId().equals(status.getId()))
                .filter(r -> r.getWorkType() == null || r.getWorkType().getId().equals(task.getWorkType().getId()))
                .max(Comparator.comparingInt((SalaryStageRule r) ->
                                (r.getStatus() != null ? 2 : 0) + (r.getWorkType() != null ? 1 : 0))
                        .thenComparingInt(SalaryStageRule::getPriority))
                .orElse(null);
    }

    private BigDecimal quantity(String calculation, OrderTask task) {
        return switch (calculation) {
            case "TASK_QUANTITY", "PERCENT_OF_TASK" ->
                    BigDecimal.valueOf(task.getQuantity() == null ? 0 : task.getQuantity());
            case "TEETH_COUNT" -> BigDecimal.valueOf(task.getToothNumbers() == null ? 0 : task.getToothNumbers().size());
            default -> BigDecimal.ONE;
        };
    }

    private BigDecimal calculate(SalaryStageRule rule, OrderTask task, BigDecimal quantity) {
        BigDecimal result = switch (rule.getCalculationType()) {
            case "PERCENT_OF_TASK" -> task.getPricePerUnit().multiply(quantity)
                    .multiply(rule.getRate()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            default -> rule.getRate().multiply(quantity);
        };
        return result.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal applyCap(SalaryPlan plan, BigDecimal available, BigDecimal extra) {
        if (plan.getMonthlyCap() == null) return available;
        if ("VARIABLE_ONLY".equals(plan.getCapMode())) {
            BigDecimal variablePayable = extra.min(plan.getMonthlyCap());
            return plan.getBaseSalary().add(variablePayable);
        }
        return available.min(plan.getMonthlyCap());
    }

    private PlanResponse map(SalaryPlan p) {
        return new PlanResponse(p.getId(), p.getUser().getId(), p.getName(), p.getBaseSalary(),
                p.getMonthlyCap(), p.getCapMode(), p.isCarryForward(), p.getEffectiveFrom(),
                p.getEffectiveTo(), p.isActive(),
                p.getId() == null ? List.of() : rules.findAllByPlanIdAndDeletedAtIsNullOrderByPriorityDesc(p.getId())
                        .stream().map(this::map).toList());
    }
    private RuleResponse map(SalaryStageRule r) {
        return new RuleResponse(r.getId(), r.getName(),
                r.getWorkType() == null ? null : r.getWorkType().getId(),
                r.getStatus() == null ? null : r.getStatus().getId(), r.getTreatment(),
                r.getCalculationType(), r.getRate(), r.getPriority(), r.getEffectiveFrom(),
                r.getEffectiveTo(), r.isActive());
    }
    private AccrualResponse map(SalaryAccrual a) {
        return new AccrualResponse(a.getId(), a.getEmployee().getId(), a.getOrderTask().getId(),
                a.getStatus().getId(), a.getStatus().getName(),
                a.getOrderTask().getWorkType() == null ? null : a.getOrderTask().getWorkType().getName(),
                a.getTreatment(), a.getCalculationType(), a.getQuantity(), a.getRate(),
                a.getAmount(), a.getEarnedAt(), a.getComment());
    }
    private void validateDates(LocalDate from, LocalDate to) {
        if (to != null && to.isBefore(from)) throw new IllegalArgumentException("effectiveTo раньше effectiveFrom");
    }
    private String code(String value) { return value.trim().toUpperCase(Locale.ROOT); }
    private void require(Set<String> values, String value, String field) {
        if (!values.contains(value)) throw new IllegalArgumentException("Неизвестный " + field + ": " + value);
    }
}

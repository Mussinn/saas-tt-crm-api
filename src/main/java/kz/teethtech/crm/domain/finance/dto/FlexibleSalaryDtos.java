package kz.teethtech.crm.domain.finance.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

public final class FlexibleSalaryDtos {
    private FlexibleSalaryDtos() {}

    public record PlanRequest(
            @NotNull UUID userId,
            @NotBlank String name,
            @NotNull @PositiveOrZero BigDecimal baseSalary,
            @Positive BigDecimal monthlyCap,
            @NotBlank String capMode,
            boolean carryForward,
            @NotNull LocalDate effectiveFrom,
            LocalDate effectiveTo,
            boolean active) {}

    public record PlanResponse(UUID id, UUID userId, String name, BigDecimal baseSalary,
                               BigDecimal monthlyCap, String capMode, boolean carryForward,
                               LocalDate effectiveFrom, LocalDate effectiveTo, boolean active,
                               List<RuleResponse> rules) {}

    public record RuleRequest(
            String name,
            UUID workTypeId,
            UUID statusId,
            @NotBlank String treatment,
            @NotBlank String calculationType,
            @NotNull @PositiveOrZero BigDecimal rate,
            int priority,
            @NotNull LocalDate effectiveFrom,
            LocalDate effectiveTo,
            boolean active) {}

    public record RuleResponse(UUID id, String name, UUID workTypeId, UUID statusId,
                               String treatment, String calculationType, BigDecimal rate,
                               int priority, LocalDate effectiveFrom, LocalDate effectiveTo,
                               boolean active) {}

    public record AccrualResponse(UUID id, UUID employeeId, UUID orderTaskId, UUID statusId,
                                  String statusName, String workTypeName, String treatment,
                                  String calculationType, BigDecimal quantity, BigDecimal rate,
                                  BigDecimal amount, ZonedDateTime earnedAt, String comment) {}

    public record CalculationResponse(UUID employeeId, ZonedDateTime start, ZonedDateTime end,
                                      BigDecimal baseSalary, BigDecimal extraAccrued,
                                      BigDecimal grossAccrued, BigDecimal carryIn,
                                      BigDecimal available, BigDecimal monthlyCap,
                                      BigDecimal payable, BigDecimal carryOut,
                                      List<AccrualResponse> accruals) {}

    public record CreateStatementRequest(@NotNull UUID employeeId, @NotNull ZonedDateTime start,
                                         @NotNull ZonedDateTime end, String comment) {}

    public record StatementResponse(UUID statementId, String status,
                                    CalculationResponse calculation) {}
}

package kz.teethtech.crm.domain.finance.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.finance.dto.FlexibleSalaryDtos.*;
import kz.teethtech.crm.domain.finance.service.FlexibleSalaryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.ZonedDateTime;
import java.util.UUID;

@RestController
@RequestMapping("salaries")
@RequiredArgsConstructor
@Tag(name = "B. Финансы и Зарплаты", description = "Гибкие планы, правила этапов и начисления")
@SecurityRequirement(name = "Bearer Authentication")
public class FlexibleSalaryController {
    private final FlexibleSalaryService service;

    @PutMapping("plans/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER')")
    @Operation(summary = "Создать или изменить план зарплаты сотрудника")
    public PlanResponse savePlan(@PathVariable UUID userId, @Valid @RequestBody PlanRequest request) {
        if (!userId.equals(request.userId())) throw new IllegalArgumentException("userId в path и body различаются");
        return service.savePlan(request);
    }

    @GetMapping("plans/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER', 'HEAD_TECHNICIAN') or authentication.principal.id == #userId")
    @Operation(summary = "Получить план зарплаты со всеми правилами")
    public PlanResponse getPlan(@PathVariable UUID userId) {
        return service.getPlan(userId);
    }

    @PostMapping("plans/{planId}/rules")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Добавить правило оплаты этапа")
    public RuleResponse addRule(@PathVariable UUID planId, @Valid @RequestBody RuleRequest request) {
        return service.addRule(planId, request);
    }

    @PutMapping("rules/{ruleId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER')")
    @Operation(summary = "Изменить правило оплаты этапа")
    public RuleResponse updateRule(@PathVariable UUID ruleId, @Valid @RequestBody RuleRequest request) {
        return service.updateRule(ruleId, request);
    }

    @DeleteMapping("rules/{ruleId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Отключить правило оплаты этапа")
    public void deleteRule(@PathVariable UUID ruleId) {
        service.deleteRule(ruleId);
    }

    @GetMapping("calculations/preview")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER', 'HEAD_TECHNICIAN') or authentication.principal.id == #employeeId")
    @Operation(summary = "Предварительный расчёт зарплаты с лимитом и переносом")
    public CalculationResponse preview(@RequestParam UUID employeeId,
                                       @RequestParam ZonedDateTime start,
                                       @RequestParam ZonedDateTime end) {
        return service.calculate(employeeId, start, end);
    }

    @PostMapping("calculations/statements")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Сформировать и запечатать ведомость по гибким правилам")
    public StatementResponse createStatement(@Valid @RequestBody CreateStatementRequest request) {
        return service.createStatement(request);
    }
}

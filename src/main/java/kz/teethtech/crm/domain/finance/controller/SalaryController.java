package kz.teethtech.crm.domain.finance.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.finance.dto.*;
import kz.teethtech.crm.domain.finance.service.SalaryService;
import kz.teethtech.crm.domain.finance.service.FinanceRuleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("salaries")
@RequiredArgsConstructor
@Tag(name = "B. Финансы и Зарплаты", description = "Управление схемами оплаты труда, расчетом ведомостей и финансовыми выплатами")
@SecurityRequirement(name = "Bearer Authentication")
public class SalaryController {

    private final SalaryService salaryService;
    private final FinanceRuleService financeRuleService;

    @GetMapping("rules/payment-types")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER')")
    @Operation(summary = "Получить типы оплаты труда", description = "Возвращает управляемые из БД типы оплаты и признаки включения оклада и сдельной части.")
    public ResponseEntity<List<SalaryPaymentTypeRuleDto>> getPaymentTypes() {
        return ResponseEntity.ok(financeRuleService.getPaymentTypes());
    }

    @PutMapping("rules/payment-types/{code}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER')")
    @Operation(summary = "Создать или изменить тип оплаты", description = "Код берётся из path. Изменение применяется при следующих расчётах без перезапуска backend.")
    public ResponseEntity<SalaryPaymentTypeRuleDto> savePaymentType(
            @PathVariable String code, @Valid @RequestBody SalaryPaymentTypeRuleDto dto) {
        return ResponseEntity.ok(financeRuleService.savePaymentType(new SalaryPaymentTypeRuleDto(
                code, dto.name(), dto.description(), dto.includesBaseSalary(), dto.includesPiecework(), dto.active())));
    }

    @GetMapping("rules/statement-statuses")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER')")
    @Operation(summary = "Получить статусы зарплатных ведомостей", description = "Возвращает статусы и управляющие признаки: начальный, оплаченный, терминальный и допускающий удаление.")
    public ResponseEntity<List<SalaryStatementStatusRuleDto>> getStatementStatuses() {
        return ResponseEntity.ok(financeRuleService.getStatementStatuses());
    }

    @PutMapping("rules/statement-statuses/{code}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER')")
    @Operation(summary = "Создать или изменить статус ведомости", description = "Код берётся из path. Уникальные назначения initial и marksPaid переключаются на новый статус атомарно.")
    public ResponseEntity<SalaryStatementStatusRuleDto> saveStatementStatus(
            @PathVariable String code, @Valid @RequestBody SalaryStatementStatusRuleDto dto) {
        return ResponseEntity.ok(financeRuleService.saveStatementStatus(new SalaryStatementStatusRuleDto(
                code, dto.name(), dto.description(), dto.initial(), dto.marksPaid(), dto.terminal(),
                dto.deletable(), dto.active())));
    }

    @GetMapping("config/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER', 'HEAD_TECHNICIAN') or authentication.principal.id == #userId")
    @Operation(
            summary = "Получить схему оплаты труда сотрудника",
            description = "🟡 **Доступ: ADMIN, FINANCIER, HEAD_TECHNICIAN или сам сотрудник** \n\nВозвращает настроенную схему зарплаты (оклад, сдельный процент, гибрид) для конкретного пользователя."
    )
    @ApiResponse(responseCode = "404", description = "Для пользователя ещё не настроена схема зарплаты")
    public ResponseEntity<SalaryConfigDto> getConfigByUserId(@PathVariable UUID userId) {
        return ResponseEntity.ok(salaryService.getConfigByUserId(userId));
    }

    @GetMapping("employees")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER')")
    @Operation(
            summary = "Список сотрудников",
            description = "🛑 **Доступ: ADMIN, FINANCIER** \n\nВозвращает список всех сотрудников для выбора при расчете зарплаты или настройке схемы."
    )
    public ResponseEntity<List<EmployeeLookupDto>> getAllEmployees() {
        return ResponseEntity.ok(salaryService.getAllEmployees());
    }

    @PostMapping("config")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER')")
    @Operation(
            summary = "Настроить схему оплаты труда сотрудника",
            description = "🛑 **Доступ: ADMIN, FINANCIER** \n\nУстанавливает активный тип оплаты из справочника payment-types, оклад и процентную ставку. Допустимые комбинации определяются флагами выбранного типа в БД."
    )
    public ResponseEntity<SalaryConfigDto> saveOrUpdateConfig(@Valid @RequestBody SalaryConfigDto dto) {
        return ResponseEntity.ok(salaryService.saveOrUpdateConfig(dto));
    }

    @PostMapping("statements")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER')")
    @Operation(
            summary = "Сформировать зарплатную ведомость",
            description = "🛑 **Доступ: ADMIN, FINANCIER** \n\nРасчет и запечатывание зарплатной ведомости за выбранный период. Привязывает выполненные заказы к ведомости во избежание повторного расчета."
    )
    public ResponseEntity<SalaryReportResponseDto> createSalaryStatement(@Valid @RequestBody SalaryCalculateRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(salaryService.createSalaryStatement(request));
    }

    @PostMapping("statements/{id}/confirm")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER')")
    @Operation(
            summary = "Подтвердить выплату по ведомости",
            description = "🛑 **Доступ: ADMIN, FINANCIER** \n\nПереводит ведомость в активный статус с признаком marksPaid=true и фиксирует дату фактической выплаты."
    )
    public ResponseEntity<Void> confirmPayment(@PathVariable UUID id) {
        salaryService.confirmPayment(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("statements/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER')")
    @Operation(summary = "Удалить допускающую удаление ведомость", description = "Удаление разрешено статусом с флагом deletable=true. Отвязывает включённые задачи, чтобы их можно было рассчитать повторно. **Доступ: ADMIN, FINANCIER**")
    public ResponseEntity<Void> deleteStatement(@PathVariable UUID id) {
        salaryService.deleteStatement(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("statements/history")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER')")
    @Operation(summary = "Получить историю ведомостей за период", description = "Границы start и end передаются в ISO-8601 с часовым поясом. Возвращаются ведомости, попавшие в период. **Доступ: ADMIN, FINANCIER**")
    public ResponseEntity<List<SalaryReportResponseDto>> getHistory(
            @RequestParam ZonedDateTime start,
            @RequestParam ZonedDateTime end) {
        return ResponseEntity.ok(salaryService.getHistory(start, end));
    }

    @GetMapping("statements/{id}/tasks")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER')")
    @Operation(
            summary = "Получить детализацию задач по ведомости",
            description = "🛑 **Доступ: ADMIN, FINANCIER** \n\nВозвращает список всех задач, вошедших в указанную ведомость."
    )
    public ResponseEntity<List<SalaryTaskDetailDto>> getTaskDetails(@PathVariable UUID id) {
        return ResponseEntity.ok(salaryService.getTaskDetailsByStatementId(id));
    }
}

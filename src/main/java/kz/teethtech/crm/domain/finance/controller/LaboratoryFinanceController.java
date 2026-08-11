package kz.teethtech.crm.domain.finance.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.finance.dto.FinancialReportRequestDto;
import kz.teethtech.crm.domain.finance.dto.LaboratoryFinancialReportDto;
import kz.teethtech.crm.domain.finance.service.LaboratoryFinanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("finance")
@RequiredArgsConstructor
@Tag(name = "9. Отчеты и Аналитика", description = "Управление сводными финансовыми отчетами, выручкой и маржинальностью лаборатории")
@SecurityRequirement(name = "Bearer Authentication")
public class LaboratoryFinanceController {

    private final LaboratoryFinanceService financeService;

    @PostMapping("report")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER')")
    @Operation(
            summary = "Получить финансовый отчёт лаборатории",
            description = "🛑 **Доступ: только ADMIN, FINANCIER** \n\n" +
                    "Формирует сводный финансовый отчет за указанный период: валовая выручка, скидки клиникам, " +
                    "фактический чистый доход, затраты на ФОТ мастеров, прибыль с учётом списанных материалов " +
                    "и маржинальность лаборатории."
    )
    public ResponseEntity<LaboratoryFinancialReportDto> getFinancialReport(@Valid @RequestBody FinancialReportRequestDto request) {
        return ResponseEntity.ok(financeService.calculateFinancialReport(request.startDate(), request.endDate()));
    }
}

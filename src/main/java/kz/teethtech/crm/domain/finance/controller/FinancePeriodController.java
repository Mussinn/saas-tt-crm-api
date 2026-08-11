package kz.teethtech.crm.domain.finance.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.finance.dto.FinancePeriodDto;
import kz.teethtech.crm.domain.finance.service.FinancePeriodService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController @RequestMapping("/finance/periods") @RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','FINANCIER')")
@Tag(name="9. Финансовые периоды", description="Закрытие периодов запрещает задним числом менять финансовые документы")
@SecurityRequirement(name="Bearer Authentication")
public class FinancePeriodController {

    private final FinancePeriodService service;

    @Operation(summary="Создать финансовый период")
    @PostMapping
    public FinancePeriodDto create(@Valid @RequestBody FinancePeriodDto dto) {
        return service.create(dto);
    }

    @Operation(summary="Закрыть финансовый период")
    @PatchMapping("/{id}/close")
    public FinancePeriodDto close(@PathVariable UUID id,
                                  @Parameter(hidden=true) @AuthenticationPrincipal(expression="id") UUID userId) {
        return service.close(id,userId);
    }

    @Operation(summary="Получить финансовые периоды")
    @GetMapping public List<FinancePeriodDto> all() {
        return service.all();
    }
}

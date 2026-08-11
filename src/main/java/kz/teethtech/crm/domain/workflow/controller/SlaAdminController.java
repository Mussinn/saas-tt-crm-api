package kz.teethtech.crm.domain.workflow.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.workflow.dto.SlaRuleDto;
import kz.teethtech.crm.domain.workflow.service.SlaService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController @RequestMapping("/admin/sla-rules") @RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','CHIEF_TECHNICIAN')")
@Tag(name="8. SLA", description="Динамические сроки предупреждения и нарушения SLA")
@SecurityRequirement(name="Bearer Authentication")
public class SlaAdminController {
    private final SlaService service;
    @Operation(summary="Получить правила SLA") @GetMapping public List<SlaRuleDto> all(){return service.all();}
    @Operation(summary="Создать правило SLA") @PostMapping public SlaRuleDto save(@Valid @RequestBody SlaRuleDto dto){return service.save(dto);}
    @Operation(summary="Изменить правило SLA") @PutMapping("/{id}") public SlaRuleDto update(@PathVariable UUID id,@Valid @RequestBody SlaRuleDto dto){return service.save(dto);}
}

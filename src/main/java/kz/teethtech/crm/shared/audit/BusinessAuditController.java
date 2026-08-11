package kz.teethtech.crm.shared.audit;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController @RequestMapping("/admin/audit") @RequiredArgsConstructor
@Tag(name = "Z. Администрирование", description = "Неизменяемый журнал критичных действий")
@SecurityRequirement(name = "Bearer Authentication")
public class BusinessAuditController {
    private final BusinessAuditService service;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Получить журнал бизнес-аудита")
    public Page<BusinessAuditDto> getAll(@ParameterObject @PageableDefault(size = 50) Pageable pageable) {
        return service.getAll(pageable);
    }
}

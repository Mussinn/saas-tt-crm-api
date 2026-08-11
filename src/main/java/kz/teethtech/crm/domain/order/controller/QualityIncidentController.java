package kz.teethtech.crm.domain.order.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.order.dto.*;
import kz.teethtech.crm.domain.order.service.QualityIncidentService;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController @RequestMapping("/tasks/{taskId}/quality-incidents") @RequiredArgsConstructor
@Tag(name="6. Брак и переделки", description="Регистрация и устранение инцидентов качества по задачам")
@SecurityRequirement(name="Bearer Authentication")
public class QualityIncidentController {

    private final QualityIncidentService service;

    @Operation(summary="Зарегистрировать брак или переделку")
    @PostMapping
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    public QualityIncidentDto create(
            @PathVariable UUID taskId,
            @Parameter(hidden=true) @AuthenticationPrincipal(expression="id") UUID userId,
            @Valid @RequestBody QualityIncidentCreateDto dto)
    {
        return service.create(taskId,userId,dto);
    }

    @Operation(summary="Получить инциденты качества задачи")
    @GetMapping
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    public Page<QualityIncidentDto> all(
            @PathVariable UUID taskId,
            @ParameterObject @PageableDefault(size=20) Pageable pageable)
    {
        return service.byTask(taskId,pageable);
    }

    @Operation(summary="Закрыть инцидент качества")
    @PatchMapping("/{incidentId}/resolve")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','CHIEF_TECHNICIAN')")
    public QualityIncidentDto resolve(
            @PathVariable UUID taskId,
            @PathVariable UUID incidentId,
            @Valid @RequestBody QualityIncidentResolveDto dto
    ){
        return service.resolve(incidentId,dto);
    }
}

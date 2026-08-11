package kz.teethtech.crm.domain.identity.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.identity.dto.DynamicRoleCreateRequest;
import kz.teethtech.crm.domain.identity.dto.DynamicRoleUpdateRequest;
import kz.teethtech.crm.domain.identity.dto.RoleResponseDto;
import kz.teethtech.crm.domain.identity.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("roles")
@RequiredArgsConstructor
@Tag(name = "1. Пользователи и Персонал", description = "Управление учетными записями сотрудников CRM и их ролями")
@SecurityRequirement(name = "Bearer Authentication")
public class RoleController {

    private final RoleService service;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CHIEF_TECHNICIAN')")
    @Operation(
            summary = "Получить системные и динамические роли",
            description = "Возвращает тип роли, количество назначенных сотрудников и использование в workflow."
    )
    public ResponseEntity<List<RoleResponseDto>> getAllRoles() {
        return ResponseEntity.ok(service.getAll());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Создать динамическую производственную роль")
    public ResponseEntity<RoleResponseDto> create(@Valid @RequestBody DynamicRoleCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createDynamic(request));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Изменить название динамической роли")
    public RoleResponseDto update(@PathVariable UUID id, @Valid @RequestBody DynamicRoleUpdateRequest request) {
        return service.updateDynamic(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Удалить неиспользуемую динамическую роль")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.deleteDynamic(id);
        return ResponseEntity.noContent().build();
    }
}

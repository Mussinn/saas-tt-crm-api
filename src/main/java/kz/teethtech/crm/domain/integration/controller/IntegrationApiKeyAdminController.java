package kz.teethtech.crm.domain.integration.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.integration.dto.*;
import kz.teethtech.crm.domain.integration.service.IntegrationApiKeyService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController @RequestMapping("/admin/integration-keys") @RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "C. Интеграции: ключи", description = "Управление отдельными ключами внешних источников")
@SecurityRequirement(name = "Bearer Authentication")
public class IntegrationApiKeyAdminController {
    private final IntegrationApiKeyService service;

    @PostMapping
    @Operation(summary = "Создать ключ", description = "Секрет возвращается только один раз в ответе создания")
    public ResponseEntity<IntegrationApiKeyCreatedDto> create(
            @Valid @RequestBody IntegrationApiKeyCreateDto request,
            @Parameter(hidden = true) @AuthenticationPrincipal(expression = "id") UUID actorId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request, actorId));
    }

    @GetMapping
    @Operation(summary = "Список ключей без секретов")
    public List<IntegrationApiKeyDto> getAll() { return service.getAll(); }

    @DeleteMapping("/{id}")
    @Operation(summary = "Отозвать ключ")
    public ResponseEntity<Void> revoke(@PathVariable UUID id) {
        service.revoke(id);
        return ResponseEntity.noContent().build();
    }
}

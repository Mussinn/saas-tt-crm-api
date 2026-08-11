package kz.teethtech.crm.domain.integration.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.integration.dto.*;
import kz.teethtech.crm.domain.integration.service.IncomingRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/integrations/incoming-requests") @RequiredArgsConstructor
@Tag(name = "C. Интеграции: входящие заявки", description = "Внешний API для Telegram, Instagram, WhatsApp и сайта")
@SecurityRequirement(name = "Integration API Key")
public class ExternalIntegrationController {
    private final IncomingRequestService service;

    @PostMapping
    @Operation(summary = "Передать заявку в CRM", description = "Создаёт только входящий черновик. Повтор sourceCode + externalId безопасен и вернёт существующую заявку с duplicate=true.")
    public ResponseEntity<IncomingRequestCreatedDto> create(@RequestHeader("X-Integration-Key") String apiKey,
            @Valid @RequestBody IncomingRequestCreateDto request) {
        IncomingRequestCreatedDto result = service.createExternal(apiKey, request);
        return ResponseEntity.status(result.duplicate() ? HttpStatus.OK : HttpStatus.CREATED).body(result);
    }
}

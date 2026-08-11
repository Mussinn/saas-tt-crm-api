package kz.teethtech.crm.domain.integration.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.integration.dto.*;
import kz.teethtech.crm.domain.integration.service.TelegramSettingsService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController @RequestMapping("/admin/integrations/telegram") @RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "C. Интеграции: Telegram", description = "Динамическая настройка Telegram-бота")
@SecurityRequirement(name = "Bearer Authentication")
public class TelegramSettingsAdminController {
    private final TelegramSettingsService service;

    @GetMapping public TelegramSettingsDto get() { return service.get(); }
    @PutMapping("/token") @Operation(summary = "Проверить и сохранить bot token")
    public TelegramSettingsDto token(@Valid @RequestBody TelegramTokenUpdateDto request,
            @AuthenticationPrincipal(expression = "id") UUID actorId) { return service.updateToken(request.token(), actorId); }
    @PutMapping public TelegramSettingsDto update(@Valid @RequestBody TelegramSettingsUpdateDto request,
            @AuthenticationPrincipal(expression = "id") UUID actorId) { return service.update(request, actorId); }
    @PostMapping("/webhook-secret/regenerate") public TelegramSettingsDto regenerate(
            @AuthenticationPrincipal(expression = "id") UUID actorId) { return service.regenerateSecret(actorId); }
    @PostMapping("/connect") public TelegramSettingsDto connect(
            @AuthenticationPrincipal(expression = "id") UUID actorId) { return service.connect(actorId); }
    @PostMapping("/disconnect") public TelegramSettingsDto disconnect(
            @AuthenticationPrincipal(expression = "id") UUID actorId) { return service.disconnect(actorId); }
    @PostMapping("/test") public void test(@Valid @RequestBody TelegramTestMessageDto request) { service.test(request); }
}

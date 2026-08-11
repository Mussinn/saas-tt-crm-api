package kz.teethtech.crm.domain.notification.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.notification.dto.*;
import kz.teethtech.crm.domain.notification.service.NotificationService;
import kz.teethtech.crm.domain.notification.service.TelegramLinkService;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.UUID;

@RestController @RequestMapping("/notifications") @RequiredArgsConstructor
@Tag(name="B. Уведомления", description="Уведомления пользователя и настройки каналов доставки")
@SecurityRequirement(name="Bearer Authentication")
public class NotificationController {
    private final NotificationService service;
    private final TelegramLinkService telegramLink;

    @Operation(summary="Получить свои уведомления") @GetMapping
    public Page<NotificationDto> mine(@Parameter(hidden=true) @AuthenticationPrincipal(expression="id") UUID userId,
                                      @ParameterObject @PageableDefault(size=30) Pageable pageable) { return service.getMine(userId,pageable); }
    @Operation(summary="Получить число непрочитанных уведомлений") @GetMapping("/unread-count")
    public Map<String,Long> unread(@Parameter(hidden=true) @AuthenticationPrincipal(expression="id") UUID userId) { return Map.of("count",service.unread(userId)); }
    @Operation(summary="Отметить уведомление прочитанным") @PatchMapping("/{id}/read")
    public ResponseEntity<Void> read(@PathVariable UUID id,@Parameter(hidden=true) @AuthenticationPrincipal(expression="id") UUID userId) { service.read(id,userId); return ResponseEntity.noContent().build(); }
    @Operation(summary="Получить настройки каналов уведомлений") @GetMapping("/preferences")
    public NotificationPreferenceDto preference(@Parameter(hidden=true) @AuthenticationPrincipal(expression="id") UUID userId) { return service.getPreference(userId); }
    @Operation(summary="Изменить настройки каналов уведомлений") @PutMapping("/preferences")
    public NotificationPreferenceDto preference(@Parameter(hidden=true) @AuthenticationPrincipal(expression="id") UUID userId,
                                                 @Valid @RequestBody NotificationPreferenceDto dto) { return service.savePreference(userId,dto); }
    @Operation(summary="Создать одноразовую ссылку для привязки Telegram") @PostMapping("/telegram-link")
    public TelegramLinkDto telegramLink(@Parameter(hidden=true) @AuthenticationPrincipal(expression="id") UUID userId) { return telegramLink.create(userId); }
    @Operation(summary="Получить состояние привязки Telegram") @GetMapping("/telegram-link")
    public TelegramLinkStatusDto telegramLinkStatus(@Parameter(hidden=true) @AuthenticationPrincipal(expression="id") UUID userId) { return telegramLink.status(userId); }
    @Operation(summary="Отключить Telegram") @DeleteMapping("/telegram-link")
    public ResponseEntity<Void> unlinkTelegram(@Parameter(hidden=true) @AuthenticationPrincipal(expression="id") UUID userId) { telegramLink.unlink(userId); return ResponseEntity.noContent().build(); }
}

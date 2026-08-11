package kz.teethtech.crm.domain.integration.controller;

import io.swagger.v3.oas.annotations.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.integration.dto.*;
import kz.teethtech.crm.domain.integration.service.IncomingRequestService;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController @RequestMapping("/incoming-requests") @RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
@Tag(name = "C. Входящие заявки диспетчера", description = "Очередь заявок и преобразование проверенной заявки в заказ CRM")
@SecurityRequirement(name = "Bearer Authentication")
public class IncomingRequestController {
    private final IncomingRequestService service;

    @GetMapping @Operation(summary = "Получить очередь входящих заявок", description = "Возвращает Slice от новых к старым с необязательным фильтром statusCode.")
    public ResponseEntity<Slice<IncomingRequestDto>> getAll(@RequestParam(required = false) String statusCode,
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(service.getAll(statusCode, pageable));
    }
    @GetMapping("/{id}") @Operation(summary = "Получить входящую заявку", description = "Возвращает контакты, текст, состояние и созданный orderId.")
    public ResponseEntity<IncomingRequestDto> get(@PathVariable UUID id) { return ResponseEntity.ok(service.get(id)); }
    @PostMapping("/{id}/review") @Operation(summary = "Взять заявку на рассмотрение", description = "Назначает статус isInReview и фиксирует диспетчера.")
    public ResponseEntity<IncomingRequestDto> review(@PathVariable UUID id, @Parameter(hidden = true) @AuthenticationPrincipal(expression = "id") UUID userId) { return ResponseEntity.ok(service.review(id, userId)); }
    @PostMapping("/{id}/reject") @Operation(summary = "Отклонить заявку", description = "Назначает терминальный статус isRejected и сохраняет причину.")
    public ResponseEntity<IncomingRequestDto> reject(@PathVariable UUID id, @Parameter(hidden = true) @AuthenticationPrincipal(expression = "id") UUID userId, @Valid @RequestBody IncomingRequestRejectDto request) { return ResponseEntity.ok(service.reject(id, userId, request)); }
    @PostMapping("/{id}/accept") @Operation(summary = "Принять заявку и создать заказ", description = "Одной транзакцией создаёт заказ штатным сервисом и связывает его с заявкой; при ошибке всё откатывается.")
    public ResponseEntity<IncomingRequestAcceptedDto> accept(@PathVariable UUID id, @Parameter(hidden = true) @AuthenticationPrincipal(expression = "id") UUID userId, @Valid @RequestBody IncomingRequestAcceptDto request) { return ResponseEntity.ok(service.accept(id, userId, request)); }
    @GetMapping("/dictionaries/sources") @Operation(summary = "Получить источники заявок", description = "Справочник источников для фильтров и интеграций.")
    public ResponseEntity<List<IntegrationDictionaryDto>> sources() { return ResponseEntity.ok(service.getSources()); }
    @GetMapping("/dictionaries/statuses") @Operation(summary = "Получить статусы заявок", description = "Справочник статусов входящей очереди.")
    public ResponseEntity<List<IntegrationDictionaryDto>> statuses() { return ResponseEntity.ok(service.getStatuses()); }
}

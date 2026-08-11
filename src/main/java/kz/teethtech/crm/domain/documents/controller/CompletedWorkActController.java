package kz.teethtech.crm.domain.documents.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.documents.dto.CompletedWorkActCandidateDto;
import kz.teethtech.crm.domain.documents.dto.CompletedWorkActDto;
import kz.teethtech.crm.domain.documents.dto.CompletedWorkActPreviewRequestDto;
import kz.teethtech.crm.domain.documents.service.CompletedWorkActService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("documents")
@RequiredArgsConstructor
@Tag(name = "10. Документы", description = "Документы для бухгалтерии и клиник")
@SecurityRequirement(name = "Bearer Authentication")
public class CompletedWorkActController {

    private final CompletedWorkActService service;

    @GetMapping("completed-work-acts")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER')")
    @Operation(
            summary = "Сформировать акт выполненных работ по закрытым заказам",
            description = "Возвращает структурированный акт за период. Frontend может использовать ответ для предпросмотра, Excel, PDF или печати."
    )
    public ResponseEntity<CompletedWorkActDto> getCompletedWorkAct(
            @Parameter(description = "Начало периода в ISO-8601")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime startDate,
            @Parameter(description = "Конец периода в ISO-8601")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime endDate,
            @Parameter(description = "Опциональный фильтр по клинике")
            @RequestParam(required = false) UUID clinicId
    ) {
        return ResponseEntity.ok(service.buildAct(startDate, endDate, clinicId));
    }

    @GetMapping("completed-work-act-candidates")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER')")
    @Operation(
            summary = "Получить закрытые ордера для акта выполненных работ",
            description = "Возвращает плоский список закрытых ордеров за период для выбора чекбоксами на frontend."
    )
    public ResponseEntity<List<CompletedWorkActCandidateDto>> getCompletedWorkActCandidates(
            @Parameter(description = "Начало периода в ISO-8601")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime startDate,
            @Parameter(description = "Конец периода в ISO-8601")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime endDate,
            @Parameter(description = "Опциональный фильтр по клинике")
            @RequestParam(required = false) UUID clinicId
    ) {
        return ResponseEntity.ok(service.findCandidates(startDate, endDate, clinicId));
    }

    @PostMapping("completed-work-acts/preview")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCIER')")
    @Operation(
            summary = "Сформировать preview акта по выбранным закрытым ордерам",
            description = "Возвращает структуру акта только по выбранным orderIds. Документ в БД пока не фиксируется."
    )
    public ResponseEntity<CompletedWorkActDto> previewCompletedWorkAct(
            @Valid @RequestBody CompletedWorkActPreviewRequestDto request
    ) {
        return ResponseEntity.ok(service.buildPreview(request.orderIds()));
    }
}

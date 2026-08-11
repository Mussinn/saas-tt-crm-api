package kz.teethtech.crm.domain.note.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.note.dto.PersonalNoteDto;
import kz.teethtech.crm.domain.note.dto.PersonalNoteRequest;
import kz.teethtech.crm.domain.note.service.PersonalNoteService;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/personal-notes")
@RequiredArgsConstructor
@Tag(name = "C. Личные заметки", description = "Приватные временные заметки текущего сотрудника")
@SecurityRequirement(name = "Bearer Authentication")
public class PersonalNoteController {

    private final PersonalNoteService service;

    @GetMapping
    @Operation(summary = "Получить свои непросроченные заметки")
    public Page<PersonalNoteDto> mine(
            @Parameter(hidden = true) @AuthenticationPrincipal(expression = "id") UUID userId,
            @RequestParam(defaultValue = "") String q,
            @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return service.getMine(userId, q, pageable);
    }

    @PostMapping
    @Operation(summary = "Создать личную заметку")
    public ResponseEntity<PersonalNoteDto> create(
            @Parameter(hidden = true) @AuthenticationPrincipal(expression = "id") UUID userId,
            @Valid @RequestBody PersonalNoteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(userId, request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Обновить свою заметку и продлить срок хранения")
    public PersonalNoteDto update(
            @PathVariable UUID id,
            @Parameter(hidden = true) @AuthenticationPrincipal(expression = "id") UUID userId,
            @Valid @RequestBody PersonalNoteRequest request) {
        return service.update(userId, id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Удалить свою заметку")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id,
            @Parameter(hidden = true) @AuthenticationPrincipal(expression = "id") UUID userId) {
        service.delete(userId, id);
        return ResponseEntity.noContent().build();
    }
}

package kz.teethtech.crm.shared.outbox;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/admin/outbox")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name="Z. Администрирование: outbox", description="Контроль событий, которые доставляются внешним системам")
@SecurityRequirement(name="Bearer Authentication")
public class OutboxAdminController {
    private final OutboxService service;

    @Operation(summary="Получить dead-letter события", description="Возвращает события, исчерпавшие лимит повторных доставок.")
    @GetMapping("/dead-letters")
    public Page<OutboxEventDto> dead(@ParameterObject @PageableDefault(size=50) Pageable pageable) {
        return service.deadLetters(pageable);
    }

    @Operation(summary="Повторить доставку события", description="Сбрасывает счётчик попыток и возвращает событие в очередь.")
    @PostMapping("/{id}/retry")
    public ResponseEntity<Void> retry(@PathVariable UUID id) {
        service.retry(id);
        return ResponseEntity.noContent().build();
    }
}

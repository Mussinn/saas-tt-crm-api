package kz.teethtech.crm.domain.note.dto;

import java.time.ZonedDateTime;
import java.util.UUID;

public record PersonalNoteDto(
        UUID id,
        String title,
        String content,
        ZonedDateTime expiresAt,
        ZonedDateTime createdAt,
        ZonedDateTime updatedAt
) {}

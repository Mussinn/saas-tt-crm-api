package kz.teethtech.crm.domain.note.dto;

import jakarta.validation.constraints.Size;

public record PersonalNoteRequest(
        @Size(max = 120, message = "Заголовок заметки не должен превышать 120 символов")
        String title,

        @Size(max = 5000, message = "Текст заметки не должен превышать 5000 символов")
        String content
) {}

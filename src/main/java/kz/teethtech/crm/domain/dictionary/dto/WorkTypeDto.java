package kz.teethtech.crm.domain.dictionary.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record WorkTypeDto(
        UUID id,

        String code,

        @NotBlank(message = "Название типа работы обязательно")
        String name,

        String description,
        boolean isActive
) {
    public WorkTypeDto(UUID id, String name, String description, boolean isActive) {
        this(id, null, name, description, isActive);
    }
}

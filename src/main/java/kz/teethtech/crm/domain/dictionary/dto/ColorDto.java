package kz.teethtech.crm.domain.dictionary.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record ColorDto(
        UUID id,

        @NotBlank(message = "Код цвета обязателен (например, A1, A2)")
        @Size(max = 50, message = "Код цвета слишком длинный")
        String code,

        String name,
        boolean isActive
) {}
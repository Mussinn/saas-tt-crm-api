package kz.teethtech.crm.domain.dictionary.dto;

import jakarta.validation.constraints.NotBlank;

public record MaterialCreateRequestDto(
        @NotBlank(message = "Название обязательно")
        String name,

        String description,

        @NotBlank(message = "Артикул обязателен")
        String nomenclatureCode,

        @NotBlank(message = "Единица измерения обязательна")
        String unit
) {}
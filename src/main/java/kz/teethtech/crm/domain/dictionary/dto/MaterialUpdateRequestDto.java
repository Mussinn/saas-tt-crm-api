package kz.teethtech.crm.domain.dictionary.dto;

public record MaterialUpdateRequestDto(
        String name,
        String description,
        Boolean isActive,
        String unit
) {}
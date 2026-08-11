package kz.teethtech.crm.domain.dictionary.dto;

import java.util.UUID;

public record MaterialDto(
        UUID id,
        String name,
        String description,
        boolean isActive,
        UUID nomenclatureId,
        String nomenclatureCode,
        String unit,
        java.math.BigDecimal currentStock
) {}
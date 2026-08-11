package kz.teethtech.crm.domain.order.dto;

import java.util.UUID;

/**
 * Lightweight autocomplete item for the order creation form.
 * code and description are optional and depend on the dictionary.
 */
public record OrderFormOptionDto(
        UUID id,
        String label,
        String code,
        String description
) {}

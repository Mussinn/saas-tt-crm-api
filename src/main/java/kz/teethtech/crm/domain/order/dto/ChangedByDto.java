package kz.teethtech.crm.domain.order.dto;

import java.util.UUID;

public record ChangedByDto(
        UUID userId,
        String fullName,
        String initials
) {}
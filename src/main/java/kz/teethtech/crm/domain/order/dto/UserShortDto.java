package kz.teethtech.crm.domain.order.dto;

import java.util.UUID;

public record UserShortDto(
        UUID id,
        String fullName
) {}

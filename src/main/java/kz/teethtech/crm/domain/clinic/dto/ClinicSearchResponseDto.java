package kz.teethtech.crm.domain.clinic.dto;

import java.util.UUID;

public record ClinicSearchResponseDto(
        UUID id,
        String name,
        String address,
        String phone
) {}
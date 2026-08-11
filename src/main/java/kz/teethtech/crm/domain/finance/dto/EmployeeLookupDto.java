package kz.teethtech.crm.domain.finance.dto;

import java.util.UUID;

public record EmployeeLookupDto(
        UUID id,
        String name,
        String email
) { }

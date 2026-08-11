package kz.teethtech.crm.domain.identity.dto;

import java.util.Set;
import java.util.UUID;

public record LoginResponseDto(
        UUID id,
        String email,
        String token,
        Set<String> roles // Теперь это набор кодов ролей
) {}

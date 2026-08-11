package kz.teethtech.crm.domain.identity.dto;

import kz.teethtech.crm.domain.identity.enums.UserStatusEnum;
import java.util.List; // Используем List
import java.util.UUID;

public record EmployeeListResponseDto(
        UUID id,
        String fullName,
//        String specialization,
        List<String> roles,
        UserStatusEnum status,
        EmployeeStatsDto stats
) {}
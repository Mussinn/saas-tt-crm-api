package kz.teethtech.crm.domain.identity.dto;

import java.util.UUID;

public record RoleResponseDto(
        UUID id,
        String code,
        String name,
        boolean systemManaged,
        long assignedUsers,
        long workflowSteps,
        boolean deletable
) {}

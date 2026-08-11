package kz.teethtech.crm.domain.order.dto;

import java.util.UUID;

public record UserAssignmentDto(UUID userId, String fullName, Long activeTaskCount, boolean isCurrent) {}

package kz.teethtech.crm.domain.warehouse.dto;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.UUID;

public record TaskStageMaterialUsageDto(
        UUID id,
        UUID reportId,
        UUID workflowStepId,
        String fromStatus,
        String toStatus,
        UUID nomenclatureId,
        String nomenclatureName,
        UUID actorId,
        BigDecimal issuedQuantity,
        BigDecimal consumedQuantity,
        BigDecimal wasteQuantity,
        BigDecimal returnedQuantity,
        String note,
        ZonedDateTime createdAt
) {}

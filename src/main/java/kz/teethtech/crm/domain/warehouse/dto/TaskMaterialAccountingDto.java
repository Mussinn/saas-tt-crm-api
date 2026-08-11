package kz.teethtech.crm.domain.warehouse.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record TaskMaterialAccountingDto(
        UUID taskId,
        boolean finalized,
        OffsetDateTime finalizedAt,
        List<TaskMaterialAccountingItemDto> items
) {}

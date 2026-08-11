package kz.teethtech.crm.domain.order.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record OrderTaskDto(
        UUID id,
        UUID orderId,
        String workTypeName,
        String workTypeCode,
        List<UUID> materialIds,
        List<String> materialNames,
        String colorCode,
        Integer quantity,
        BigDecimal totalAmount,
        String currentStatusFormName,
        String currentStatusCode,
        String dentalTechnicianFullName,
        List<Integer> toothNumbers,
        List<UUID> allowedNextStatusIds
) {}

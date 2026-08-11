package kz.teethtech.crm.domain.order.dto;

import jakarta.validation.Valid;
import kz.teethtech.crm.domain.order.enums.AssignmentMode;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record OrderTaskUpdateRequestDto(
        UUID workTypeId,
        Integer quantity,
        UUID colorId,
        List<UUID> materialIds,
        BigDecimal pricePerUnit,
        BigDecimal discountPercent,
        List<Integer> toothNumbers,
        AssignmentMode assignmentMode,
        @Valid
        List<StatusAssigneeRequestDto> statusAssignees
) {
}

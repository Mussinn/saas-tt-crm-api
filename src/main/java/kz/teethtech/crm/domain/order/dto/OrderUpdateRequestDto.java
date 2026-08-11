package kz.teethtech.crm.domain.order.dto;

import java.time.LocalDate;

public record OrderUpdateRequestDto(
        LocalDate deadline,
        String comment
) {
}

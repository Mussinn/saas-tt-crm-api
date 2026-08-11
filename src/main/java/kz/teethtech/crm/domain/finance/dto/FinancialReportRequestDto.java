package kz.teethtech.crm.domain.finance.dto;

import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;

public record FinancialReportRequestDto(
        @NotNull(message = "Дата начала обязательна")
        ZonedDateTime startDate,

        @NotNull(message = "Дата окончания обязательна")
        ZonedDateTime endDate
) {}
package kz.teethtech.crm.domain.finance.dto;

import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.UUID;

public record SalaryCalculateRequestDto(
        @NotNull(message = "Укажите ID сотрудника")
        UUID employeeId,

        @NotNull(message = "Укажите начало периода")
        ZonedDateTime startDate,

        @NotNull(message = "Укажите конец периода")
        ZonedDateTime endDate,

        String comment
) {}
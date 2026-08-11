package kz.teethtech.crm.domain.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Возврат задачи на предыдущий производственный этап из-за брака. */
public record ReturnTaskForReworkRequestDto(
        @NotNull UUID targetStatusId,
        @NotNull UUID assignedTo,
        @NotBlank String incidentType,
        @NotBlank String reasonCode,
        @NotBlank String description,
        BigDecimal materialLossAmount,
        BigDecimal salaryDeductionAmount,
        @Valid List<ReworkStockWriteOffDto> stockWriteOffs
) {}

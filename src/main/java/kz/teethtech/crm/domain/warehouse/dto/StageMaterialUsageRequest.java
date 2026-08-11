package kz.teethtech.crm.domain.warehouse.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record StageMaterialUsageRequest(
        @NotNull UUID nomenclatureId,
        @NotNull @DecimalMin("0.0001") BigDecimal issuedQuantity,
        @NotNull @DecimalMin("0.0000") BigDecimal consumedQuantity,
        @NotNull @DecimalMin("0.0000") BigDecimal wasteQuantity,
        @NotNull @DecimalMin("0.0000") BigDecimal returnedQuantity,
        String note
) {}

package kz.teethtech.crm.domain.order.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

/** Дополнительный материал, фактически расходуемый при переделке. */
public record ReworkStockWriteOffDto(
        @NotNull UUID nomenclatureId,
        @NotNull @DecimalMin(value = "0.0001") BigDecimal quantity
) {}

package kz.teethtech.crm.domain.finance.dto;

import jakarta.validation.constraints.NotBlank;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Управляемый тип оплаты труда")
public record SalaryPaymentTypeRuleDto(
        @Schema(example = "HYBRID", description = "Уникальный стабильный код") @NotBlank String code,
        @Schema(example = "Оклад и сдельная часть") @NotBlank String name,
        String description,
        boolean includesBaseSalary,
        boolean includesPiecework,
        boolean active
) {}

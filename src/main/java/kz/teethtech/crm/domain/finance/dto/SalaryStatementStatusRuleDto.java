package kz.teethtech.crm.domain.finance.dto;

import jakarta.validation.constraints.NotBlank;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Управляемый статус зарплатной ведомости")
public record SalaryStatementStatusRuleDto(
        @Schema(example = "PAID", description = "Уникальный стабильный код") @NotBlank String code,
        @Schema(example = "Оплачено") @NotBlank String name,
        String description,
        boolean initial,
        boolean marksPaid,
        boolean terminal,
        boolean deletable,
        boolean active
) {}

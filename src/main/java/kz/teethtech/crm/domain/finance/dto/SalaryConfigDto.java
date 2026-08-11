package kz.teethtech.crm.domain.finance.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record SalaryConfigDto(
        UUID userId,
        String paymentTypeCode,
        BigDecimal baseSalary,
        BigDecimal commissionPercent
) {}

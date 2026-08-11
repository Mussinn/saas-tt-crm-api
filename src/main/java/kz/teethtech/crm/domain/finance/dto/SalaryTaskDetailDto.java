package kz.teethtech.crm.domain.finance.dto;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.UUID;

public record SalaryTaskDetailDto(
        UUID taskId,
        String orderNumber,
        String workTypeName,
        int quantity,
        BigDecimal taskAmount,
        BigDecimal earnedAmount,
        ZonedDateTime completedAt
) {}
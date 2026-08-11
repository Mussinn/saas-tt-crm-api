package kz.teethtech.crm.domain.finance.dto;


import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

public record SalaryReportResponseDto(
        UUID statementId,
        UUID employeeId,
        String employeeName,
        String paymentTypeCode,
        String statusCode,
        ZonedDateTime startDate,
        ZonedDateTime endDate,
        BigDecimal baseSalaryAmount,
        BigDecimal pieceworkAmount,
        BigDecimal totalAmount,
        int totalTasksCount,
        List<SalaryTaskDetailDto> tasks
) {}

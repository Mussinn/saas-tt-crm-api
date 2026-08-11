package kz.teethtech.crm.domain.documents.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record CompletedWorkActCandidateDto(
        UUID orderId,
        String orderNumber,
        UUID clinicId,
        String clinicName,
        String patientName,
        String doctorName,
        OffsetDateTime completedAt,
        int taskCount,
        BigDecimal totalAmount,
        BigDecimal paidAmount,
        BigDecimal debtAmount,
        String actStatus
) {}

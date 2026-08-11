package kz.teethtech.crm.domain.documents.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

public record CompletedWorkActDto(
        String documentNumber,
        String title,
        ZonedDateTime generatedAt,
        ZonedDateTime startDate,
        ZonedDateTime endDate,
        int clinicCount,
        int orderCount,
        int taskCount,
        BigDecimal totalAmount,
        BigDecimal paidAmount,
        BigDecimal debtAmount,
        List<CompletedWorkActClinicDto> clinics
) {
    public record CompletedWorkActClinicDto(
            UUID clinicId,
            String clinicName,
            String bin,
            String address,
            String phone,
            int orderCount,
            int taskCount,
            BigDecimal totalAmount,
            BigDecimal paidAmount,
            BigDecimal debtAmount,
            List<CompletedWorkActOrderDto> orders
    ) {}

    public record CompletedWorkActOrderDto(
            UUID orderId,
            String orderNumber,
            OffsetDateTime completedAt,
            String patientName,
            String doctorName,
            BigDecimal totalAmount,
            BigDecimal paidAmount,
            BigDecimal debtAmount,
            List<CompletedWorkActLineDto> lines
    ) {}

    public record CompletedWorkActLineDto(
            UUID taskId,
            String workType,
            int quantity,
            BigDecimal pricePerUnit,
            BigDecimal discountPercent,
            BigDecimal discountAmount,
            BigDecimal totalAmount
    ) {}
}

package kz.teethtech.crm.domain.integration.dto;

import java.time.ZonedDateTime;
import java.util.UUID;

public record IncomingRequestDto(
        UUID id, String sourceCode, String sourceName, String externalId,
        String statusCode, String statusName, boolean terminal,
        String customerName, String phone, String username, String message,
        String clinicName, String doctorName, String patientName, String workTypeText,
        ZonedDateTime desiredDeadline, ZonedDateTime externalCreatedAt,
        String dispatcherComment, String rejectionReason,
        UUID processedById, String processedByName, ZonedDateTime processedAt,
        UUID createdOrderId, ZonedDateTime createdAt, ZonedDateTime updatedAt
) {}

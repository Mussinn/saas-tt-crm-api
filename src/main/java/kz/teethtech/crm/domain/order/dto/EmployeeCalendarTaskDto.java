package kz.teethtech.crm.domain.order.dto;

import java.time.LocalDate;
import java.util.UUID;

public record EmployeeCalendarTaskDto(
        UUID taskId,
        UUID orderId,
        String orderNumber,
        LocalDate deadline,
        String patientName,
        String clinicName,
        String workTypeName,
        String workTypeCode,
        String statusName,
        String statusCode,
        String statusColor,
        Integer quantity
) {}

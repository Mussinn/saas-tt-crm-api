package kz.teethtech.crm.domain.clinic.dto;

import java.math.BigDecimal;

public record ClinicOrderRowDto(
        String id,            // Номер заказа, например "#101"
        String patientName,   // "Алиев К."
        String summaryWork,   // Краткое описание тех. задания: "Коронка цирконий"
        boolean isActive,        // Системный статус, например: "IN_PROGRESS" -> фронтенд покажет "В РАБОТЕ"
        BigDecimal totalAmount, // Сумма заказа (25 000 ₸)
        BigDecimal paidAmount   // Сколько уже оплачено (0 ₸)
) {}
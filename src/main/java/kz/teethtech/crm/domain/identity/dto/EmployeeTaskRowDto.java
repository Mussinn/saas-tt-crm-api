package kz.teethtech.crm.domain.identity.dto;

import java.time.LocalDate;

public record EmployeeTaskRowDto(
        String id,          // Номер наряда, например "TT–201"
        String patientName, // "Алиев К."
        String workType,    // "Коронка"
        String material,    // "Zirconia"
        LocalDate deadline, // 2026-04-15
        String status,      // "МОДЕЛИРОВАНИЕ", "НУЖНО СДЕЛАТЬ"
        String priority     // "HIGH", "URGENT", "MEDIUM"
) {}
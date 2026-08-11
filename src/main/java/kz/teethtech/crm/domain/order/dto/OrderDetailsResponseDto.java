package kz.teethtech.crm.domain.order.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record OrderDetailsResponseDto(
        // --- Самый верхний статус-бар ---
        UUID id,
        String orderNumber,
        boolean active,
        LocalDate deadline,

        // --- Левая белая панель данных ---
        String patientFullName,
        String doctorFullName,
        ClinicShortDto clinic,
        String summaryWorkType,

        // --- Правая панель "Команда наряда" ---
        List<UserShortDto> orderTechnicians,
        List<UserShortDto> orderOperators
 ) {}
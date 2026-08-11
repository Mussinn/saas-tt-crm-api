package kz.teethtech.crm.domain.order.dto;

import java.util.UUID;

// Краткая инфо о клинике (чтобы фронт мог сделать ссылку кликабельной)
public record ClinicShortDto(
        UUID id,
        String name
) {}

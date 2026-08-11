package kz.teethtech.crm.domain.order.dto;

import kz.teethtech.crm.domain.order.enums.HistoryEventType;

import java.time.ZonedDateTime;
import java.util.UUID;

public record TaskHistoryEventDto(
        UUID id,
        HistoryEventType eventType,
        String fieldName,
        String oldValue,
        String newValue,
        ZonedDateTime changedAt,
        ChangedByDto changedBy
) {}

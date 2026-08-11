package kz.teethtech.crm.domain.order.dto;

import java.util.List;

// Финальный ответ контроллера
public record TaskHistorySliceDto(
        List<TaskHistoryEventDto> content,
        int page,
        int size,
        boolean hasNext
) {}
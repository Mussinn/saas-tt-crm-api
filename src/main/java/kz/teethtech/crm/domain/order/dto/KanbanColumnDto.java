package kz.teethtech.crm.domain.order.dto;

import java.util.List;

public record KanbanColumnDto(
        String statusName,         // Системный код: "NEED_TO_DO", "MODELLING", "MILLING", "PROCESSING", "READY"
        String title,              // Видимое название: "НУЖНО СДЕЛАТЬ", "МОДЕЛИРОВАНИЕ", "ФРЕЗЕРОВКА" и т.д.
        Integer taskCount,         // Количество задач в этой колонке (счетчик на бейдже, например, 1 или 0)
        List<OrderTaskDto> tasks   // Список карточек задач, находящихся на этом этапе
) {}

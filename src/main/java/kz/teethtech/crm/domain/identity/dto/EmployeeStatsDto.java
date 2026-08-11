package kz.teethtech.crm.domain.identity.dto;

import java.math.BigDecimal;

public record EmployeeStatsDto(
        Integer completed,    // Выполнено
        Integer inProgress,   // В процессе
        Integer overdue,      // Просрочено
        Integer totalTasks,   // Всего задач
        BigDecimal avgDays,   // Средний срок выполнения
        Integer timelyPercent // Процент выполнения вовремя
) {}
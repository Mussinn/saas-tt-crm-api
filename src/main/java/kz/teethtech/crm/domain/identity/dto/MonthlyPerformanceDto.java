package kz.teethtech.crm.domain.identity.dto;

public record MonthlyPerformanceDto(
        String month,      // "Янв", "Фев", "Мар"
        Integer taskCount  // 12, 15, 9
) {}
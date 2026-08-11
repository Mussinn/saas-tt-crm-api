package kz.teethtech.crm.domain.order.dto;

import java.util.List;

public record EmployeeCalendarDto(
        int year,
        int month,
        List<EmployeeCalendarDayDto> days
) {}

package kz.teethtech.crm.domain.order.dto;

import java.time.LocalDate;
import java.util.List;

public record EmployeeCalendarDayDto(
        LocalDate date,
        int taskCount,
        List<EmployeeCalendarTaskDto> tasks
) {}

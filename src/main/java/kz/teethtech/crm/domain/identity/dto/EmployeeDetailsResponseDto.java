package kz.teethtech.crm.domain.identity.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record EmployeeDetailsResponseDto(
        UUID id,
        String fullName,            // "Алексей Смирнов"
        String specialization,      // "Универсал"
        String role,                // "ТЕХНИК", "ОПЕРАТОР"
        String status,              // "ЗАНЯТ", "АКТИВЕН"

        // Блок "Контакты"
        String phone,               // "+7 777 111 22 33"
        String email,               // "alexey@teethtech.local"
        LocalDate joinedDate,       // 2025-01-12

        // Карточки KPI (верхняя панель)
        Integer completedCount,     // 48
        Integer inProgressCount,    // 6
        Integer overdueCount,       // 2
        Integer timelyPercent,      // 91

        // Быстрая сводка (правая панель)
        Integer activeTasksCount,   // 3
        Integer completedInList,    // 0
        Integer urgentTasksCount,   // 1
        String avgExecutionTime,    // "3.8 дн."

        // Списки и графики (нижняя часть)
        List<EmployeeTaskRowDto> currentTasks,
        List<MonthlyPerformanceDto> monthlyDynamics,

        // Текст для синего блока "Performance Note"
        String aiPerformanceNote
) {}
package kz.teethtech.crm.domain.analytics.dto;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

public record OrderTaskDashboardDto(
        // Метрики сверху
        long totalTasksCount,
        long inProgressTasksCount,
        long onReviewTasksCount,
        long overdueTasksCount,

        // Динамические колонки Канбана
        List<DashboardColumnDto> columns,

        // Секция "Последние готовые задачи"
        long totalCompletedCount,
        List<CompletedTaskDto> recentCompletedTasks
) {
    public record DashboardColumnDto(
            String statusCode,
            String statusName,
            int count,
            List<DashboardTaskCardDto> tasks
    ) {}

    public record DashboardTaskCardDto(
            UUID id,
            UUID orderId,
            String orderNumber,
            String patientName,
            String clinicName,
            String doctorName,
            String workTypeName,
            List<UUID> materialIds,
            List<String> materialNames,
            String colorCode,
            Integer quantity,
            List<Integer> toothNumbers,
            String technicianName,
            LocalDate deadline,
            boolean isOverdue
    ) {}

    public record CompletedTaskDto(
            UUID id,
            String orderNumber,
            String patientName,
            String workTypeName,
            String technicianName,
            ZonedDateTime completedAt
    ) {}
}

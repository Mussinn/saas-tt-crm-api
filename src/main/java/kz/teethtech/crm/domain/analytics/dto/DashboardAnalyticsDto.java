package kz.teethtech.crm.domain.analytics.dto;

import java.io.Serializable;
import java.util.Map;

public record DashboardAnalyticsDto(
        long completedThisMonth,
        int completedPercentageChange,
        long inProgressCount,
        int inProgressChange,
        long overdueCount,
        int overdueChange,
        double averageCompletionDays,
        int averageDaysChange,
        long paidOrdersCount,
        long unpaidOrdersCount,
        long totalOrdersCount,
        Map<String, Long> stageLoads,
        Map<String, Long> materialShares
) implements Serializable {
    private static final long serialVersionUID = 1L;
}
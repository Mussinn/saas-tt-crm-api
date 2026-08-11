package kz.teethtech.crm.domain.identity.dto;

import java.math.BigDecimal;
import java.util.UUID;

public interface EmployeeStatsProjection {
    UUID getEmployeeId();
    long getTotalTasks();
    long getCompletedTasks();
    long getActiveTasks();

    // Новые поля:
    long getOverdueTasks();
    BigDecimal getEarnedMoney();
    long getUniqueOrdersCount();
}
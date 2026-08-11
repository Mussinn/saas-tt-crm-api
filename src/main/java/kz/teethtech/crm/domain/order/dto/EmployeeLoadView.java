package kz.teethtech.crm.domain.order.dto;

import java.util.UUID;

public interface EmployeeLoadView {
    UUID getEmployeeId();
    Long getTaskCount();
}
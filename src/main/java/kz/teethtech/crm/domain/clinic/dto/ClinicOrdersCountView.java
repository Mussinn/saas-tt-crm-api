package kz.teethtech.crm.domain.clinic.dto;

import java.util.UUID;

public interface ClinicOrdersCountView {
    UUID getClinicId();

    long getTotalOrders();
    long getActiveOrders();
    long getCompletedOrders();
}

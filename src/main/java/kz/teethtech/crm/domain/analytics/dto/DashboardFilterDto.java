package kz.teethtech.crm.domain.analytics.dto;

import java.util.UUID;

public record DashboardFilterDto(
        String search,      // Поиск: заказ, пациент, клиника, врач, задача
        String workTypeCode, // Тип заказа/работы
        UUID statusId        // Этап
) {}
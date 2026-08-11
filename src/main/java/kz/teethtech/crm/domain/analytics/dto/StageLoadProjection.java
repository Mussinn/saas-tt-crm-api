package kz.teethtech.crm.domain.analytics.dto;

public interface StageLoadProjection {

    // Сюда прилетит имя статуса (например, "Моделирование")
    String getStatusName();

    // Сюда прилетит количество нарядов на этом этапе
    Long getOrderCount();
}
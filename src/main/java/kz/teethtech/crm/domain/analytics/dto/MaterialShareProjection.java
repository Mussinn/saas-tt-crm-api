package kz.teethtech.crm.domain.analytics.dto;

public interface MaterialShareProjection {

    // Сюда прилетит название материала из t_materials (например, "Zirconia")
    String getMaterialName();

    // Сюда прилетит общее количество задач, где этот материал используется
    Long getUsageCount();
}
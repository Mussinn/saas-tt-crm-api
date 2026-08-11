package kz.teethtech.crm.domain.warehouse.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;
import java.util.UUID;

public record ConsumptionNormRequestDto(

        @NotNull(message = "ID типа работы (WorkType) обязателен для заполнения")
        UUID workTypeId,

        @NotNull(message = "ID материала (Material) обязателен для заполнения")
        UUID materialId,

        @NotNull(message = "ID номенклатуры на складе (Nomenclature) обязателен для заполнения")
        UUID nomenclatureId,

        @NotNull(message = "Норма расхода должна быть указана")
        @Positive(message = "Норма расхода должна быть строго больше нуля")
        BigDecimal normQuantity,

        @DecimalMin(value = "0.00", message = "Процент технологических потерь не может быть отрицательным")
        @DecimalMax(value = "100.00", message = "Процент технологических потерь не может превышать 100")
        BigDecimal wastePercent
) {}

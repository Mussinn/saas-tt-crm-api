package kz.teethtech.crm.domain.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import kz.teethtech.crm.domain.order.enums.AssignmentMode;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record OrderTaskCreateRequestDto(

        @NotNull(message = "Необходимо выбрать вид работы")
        UUID workTypeId,

        @NotNull(message = "Укажите количество единиц")
        @Min(value = 1, message = "Количество должно быть не менее 1")
        Integer quantity,

        List<Integer> toothNumbers,

        UUID orderId,

        @NotNull(message = "Необходимо указать цвет")
        UUID colorId,

        @jakarta.validation.constraints.NotEmpty(message = "Необходимо выбрать хотя бы один материал")
        List<@NotNull UUID> materialIds,

        @NotNull(message = "Укажите цену за 1 единицу")
        @DecimalMin(value = "0.0", message = "Цена не может быть отрицательной")
        BigDecimal pricePerUnit,

        @NotNull(message = "Укажите процент скидки")
        @DecimalMin(value = "0.0", message = "Скидка не может быть меньше 0%")
        BigDecimal discountPercent,

        /**
         * AUTO — назначение по наименьшей нагрузке при смене статуса.
         * PREASSIGNED — ответственные задаются в statusAssignees заранее.
         * Если null — используется AUTO.
         */
        AssignmentMode assignmentMode,

        /**
         * Обязательно при assignmentMode = PREASSIGNED:
         * ответственный для каждого промежуточного статуса workflow (кроме старта и закрытия).
         */
        @Valid
        List<StatusAssigneeRequestDto> statusAssignees
) {}

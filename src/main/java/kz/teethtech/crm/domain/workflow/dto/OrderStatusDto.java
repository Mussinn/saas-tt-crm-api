package kz.teethtech.crm.domain.workflow.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record OrderStatusDto(
        UUID id,

        @NotBlank(message = "Код статуса обязателен")
        String code,

        @NotBlank(message = "Название статуса обязательно")
        String name,

        String description,
        Integer sortOrder,
        String colorHex,
        boolean initial,
        boolean terminal,
        boolean review
) {
    public OrderStatusDto(UUID id, String code, String name, String description, Integer sortOrder, String colorHex) {
        this(id, code, name, description, sortOrder, colorHex, false, false, false);
    }
}

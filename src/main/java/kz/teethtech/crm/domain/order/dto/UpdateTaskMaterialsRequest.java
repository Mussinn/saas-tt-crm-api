package kz.teethtech.crm.domain.order.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record UpdateTaskMaterialsRequest(
        @NotEmpty(message = "Задача должна содержать хотя бы один материал")
        List<@NotNull(message = "ID материала не может быть null") UUID> materialIds
) {
}

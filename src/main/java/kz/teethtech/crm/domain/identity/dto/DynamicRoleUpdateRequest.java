package kz.teethtech.crm.domain.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DynamicRoleUpdateRequest(
        @NotBlank(message = "Название роли обязательно")
        @Size(max = 255, message = "Название роли не должно превышать 255 символов")
        String name
) {}

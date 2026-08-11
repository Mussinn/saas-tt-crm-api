package kz.teethtech.crm.domain.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DynamicRoleCreateRequest(
        @NotBlank(message = "Код роли обязателен")
        @Size(max = 45, message = "Код роли не должен превышать 45 символов без префикса ROLE_")
        String code,

        @NotBlank(message = "Название роли обязательно")
        @Size(max = 255, message = "Название роли не должно превышать 255 символов")
        String name
) {}

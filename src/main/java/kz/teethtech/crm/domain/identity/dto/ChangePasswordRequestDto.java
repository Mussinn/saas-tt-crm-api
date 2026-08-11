package kz.teethtech.crm.domain.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequestDto(
        @NotBlank
        @Size(min = 6, message = "Пароль должен быть не менее 6 символов")
        String newPassword
) {}
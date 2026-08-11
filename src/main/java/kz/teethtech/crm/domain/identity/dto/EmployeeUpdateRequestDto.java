package kz.teethtech.crm.domain.identity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;

public record EmployeeUpdateRequestDto(
        String name,

        @Email(message = "Некорректный формат email адреса")
        String email,

        @Pattern(regexp = "^(\\+7|8)?\\s?\\(?7\\d{2}\\)?\\s?\\d{3}\\s?\\d{2}\\s?\\d{2}$",
                message = "Неверный формат номера телефона")
        String phone,

        String role,
        String status
) {}
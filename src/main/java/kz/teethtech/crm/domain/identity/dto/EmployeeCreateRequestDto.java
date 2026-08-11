package kz.teethtech.crm.domain.identity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record EmployeeCreateRequestDto(

        @NotBlank(message = "Имя сотрудника обязательно для заполнения")
        String fullName,

        @NotBlank(message = "Email обязателен для заполнения")
        @Email(message = "Неверный формат электронной почты")
        String email,

        @NotBlank(message = "Номер телефона обязателен для заполнения")
        // Регулярка для проверки казахстанских номеров (например: +7 777 123 45 67 или 8777...)
        @Pattern(regexp = "^(\\+7|8)?\\s?\\(?7\\d{2}\\)?\\s?\\d{3}\\s?\\d{2}\\s?\\d{2}$",
                message = "Неверный формат номера телефона")
        String phone,

        @NotBlank(message = "Необходимо выбрать роль сотрудника")
        String role,

        @NotBlank(message = "Необходимо пароль сотрудника")
        String password
) {}
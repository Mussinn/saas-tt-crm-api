package kz.teethtech.crm.domain.clinic.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ClinicCreateRequestDto(

        @NotBlank(message = "Название клиники обязательно для заполнения")
        @Size(max = 255, message = "Название клиники не должно превышать 255 символов")
        String name,

        @NotBlank(message = "Укажите контактное лицо (ФИО администратора или врача)")
        @Size(max = 255, message = "ФИО контактного лица слишком длинное")
        String contactPerson,

        @Pattern(
                regexp = "^(\\+7|8|7)?7\\d{9}$",
                message = "Неверный формат номера телефона. Используйте формат +77770000000"
        )
        String phone,

        @Email(message = "Некорректный формат email адреса")
        @Size(max = 255, message = "Email не должен превышать 255 символов")
        String email,

        @Size(max = 500, message = "Адрес не должен превышать 500 символов")
        String address,

        @Pattern(regexp = "^\\d{12}$", message = "БИН должен состоять ровно из 12 цифр")
        String bin
) {}
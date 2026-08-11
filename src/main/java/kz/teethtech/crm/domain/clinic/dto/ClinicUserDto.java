package kz.teethtech.crm.domain.clinic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClinicUserDto(
        @NotBlank(message = "Укажите ФИО")
        @Size(max = 255, message = "ФИО слишком длинное")
        String fullName
) {}
package kz.teethtech.crm.domain.clinic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClinicUpdateRequestDto(
        @NotBlank(message = "Название клиники не может быть пустым")
        @Size(max = 255, message = "Название не должно превышать 255 символов")
        String name,

        String address,
        String phone,
        String email,
        String contactPerson,

        @Size(max = 50, message = "БИН не должен превышать 50 символов")
        String bin
) {}
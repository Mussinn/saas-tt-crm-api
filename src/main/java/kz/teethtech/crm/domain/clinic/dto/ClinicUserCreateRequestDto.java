package kz.teethtech.crm.domain.clinic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ClinicUserCreateRequestDto(
        @NotBlank(message = "ID клиники обязательно для заполнения")
        UUID clinic_id,

        @NotBlank(message = "Укажите ФИО пациента")
        @Size(max = 255, message = "ФИО пациента слишком длинное")
        String patient_full_name
) {}

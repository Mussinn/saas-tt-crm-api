package kz.teethtech.crm.domain.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record OrderCreateRequestDto(

        @NotNull(message = "Необходимо выбрать клинику")
        UUID clinicId,

        @NotBlank(message = "ФИО Пациента обязательно для заполнения")
        String patientFullName,

        @NotBlank(message = "ФИО Врача обязательно для заполнения")
        String doctorFullName,

        @NotNull(message = "Укажите срок исполнения заказа")
        LocalDate deadline,

        UUID dentalTechnicianId,

        UUID cadCamOperatorId,

        String comment,

        @NotEmpty(message = "Заказ должен содержать хотя бы одну техническую задачу")
        @Valid
        List<OrderTaskCreateRequestDto> tasks
) {}
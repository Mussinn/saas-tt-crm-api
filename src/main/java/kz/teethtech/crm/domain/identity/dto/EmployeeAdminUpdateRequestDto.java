package kz.teethtech.crm.domain.identity.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

public record EmployeeAdminUpdateRequestDto(
        @NotEmpty(message = "Список ролей не может быть пустым")
        List<String> roles, // Список кодов ролей

        @NotBlank(message = "Статус не может быть пустым")
        String status
) {}
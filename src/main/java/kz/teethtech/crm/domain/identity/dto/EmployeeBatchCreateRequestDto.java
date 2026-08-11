package kz.teethtech.crm.domain.identity.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record EmployeeBatchCreateRequestDto(
        @NotEmpty(message = "Список сотрудников не может быть пустым")
        @Valid // Важно! Чтобы валидировался каждый элемент внутри списка
        List<EmployeeCreateRequestDto> employees
) {}
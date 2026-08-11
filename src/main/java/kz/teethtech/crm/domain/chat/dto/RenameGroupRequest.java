package kz.teethtech.crm.domain.chat.dto;

import jakarta.validation.constraints.*;

public record RenameGroupRequest(@NotBlank @Size(max = 150) String title) {}

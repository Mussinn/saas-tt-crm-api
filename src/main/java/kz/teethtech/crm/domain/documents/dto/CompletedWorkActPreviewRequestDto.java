package kz.teethtech.crm.domain.documents.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;
import java.util.UUID;

public record CompletedWorkActPreviewRequestDto(
        @NotEmpty(message = "Выберите хотя бы один закрытый ордер")
        List<UUID> orderIds
) {}

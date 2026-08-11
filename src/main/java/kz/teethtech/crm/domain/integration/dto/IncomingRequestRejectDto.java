package kz.teethtech.crm.domain.integration.dto;

import jakarta.validation.constraints.NotBlank;

public record IncomingRequestRejectDto(@NotBlank String reason) {}

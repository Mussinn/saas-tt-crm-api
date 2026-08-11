package kz.teethtech.crm.domain.identity.dto;

import jakarta.validation.constraints.NotBlank;

public record AuthSessionRequest(@NotBlank String refreshToken) {}

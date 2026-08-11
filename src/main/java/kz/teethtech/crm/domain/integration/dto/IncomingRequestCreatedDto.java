package kz.teethtech.crm.domain.integration.dto;

import java.time.ZonedDateTime;
import java.util.UUID;

public record IncomingRequestCreatedDto(UUID id, String statusCode, boolean duplicate, ZonedDateTime createdAt) {}

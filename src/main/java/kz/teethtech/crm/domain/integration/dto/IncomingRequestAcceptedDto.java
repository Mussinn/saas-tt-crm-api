package kz.teethtech.crm.domain.integration.dto;

import java.util.UUID;

public record IncomingRequestAcceptedDto(UUID requestId, UUID orderId, String orderNumber, String statusCode) {}

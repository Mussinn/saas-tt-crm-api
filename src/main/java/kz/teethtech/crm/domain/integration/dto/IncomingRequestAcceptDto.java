package kz.teethtech.crm.domain.integration.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import kz.teethtech.crm.domain.order.dto.OrderCreateRequestDto;

public record IncomingRequestAcceptDto(@NotNull @Valid OrderCreateRequestDto order, String dispatcherComment) {}

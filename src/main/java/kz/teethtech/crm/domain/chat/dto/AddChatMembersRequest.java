package kz.teethtech.crm.domain.chat.dto;

import jakarta.validation.constraints.*;
import java.util.Set;
import java.util.UUID;

public record AddChatMembersRequest(@NotNull @Size(min = 1, max = 99) Set<UUID> userIds) {}

package kz.teethtech.crm.domain.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;
import java.util.UUID;

public record CreateGroupChatRequest(
        @NotBlank @Size(max = 150) String title,
        @NotNull @Size(min = 1, max = 99) Set<UUID> memberIds
) {}

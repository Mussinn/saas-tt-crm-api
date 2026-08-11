package kz.teethtech.crm.domain.chat.dto;

import kz.teethtech.crm.domain.chat.entity.ParticipantRole;
import java.time.ZonedDateTime;
import java.util.UUID;

public record ChatMemberDto(UUID userId, String name, ParticipantRole role, ZonedDateTime joinedAt) {}

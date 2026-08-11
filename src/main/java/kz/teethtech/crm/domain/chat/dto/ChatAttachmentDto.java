package kz.teethtech.crm.domain.chat.dto;

import java.util.UUID;

public record ChatAttachmentDto(UUID id, String fileName, String contentType, long fileSize) {}

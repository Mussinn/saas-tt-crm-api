package kz.teethtech.crm.domain.storage.dto;

import kz.teethtech.crm.domain.storage.enums.AttachmentType;

import java.util.UUID;

// ── Ответ после успешной загрузки ──────────────────────────────────────────
public record AttachmentResponse(
        UUID id,
        String fileName,
        String storagePath,
        String contentType,
        Long fileSize,
        AttachmentType attachmentType
) {}
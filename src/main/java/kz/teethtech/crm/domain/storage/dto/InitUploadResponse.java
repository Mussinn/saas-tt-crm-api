package kz.teethtech.crm.domain.storage.dto;

public record InitUploadResponse(
        String fileId,
        String uploadId,
        String filePath
) {}
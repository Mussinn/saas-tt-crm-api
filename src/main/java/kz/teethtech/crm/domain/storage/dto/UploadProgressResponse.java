package kz.teethtech.crm.domain.storage.dto;

public record UploadProgressResponse(
        String fileId,
        double progressPercent,
        int uploadedParts,
        int totalParts
) {}
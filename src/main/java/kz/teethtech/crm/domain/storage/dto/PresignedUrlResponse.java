package kz.teethtech.crm.domain.storage.dto;

public record PresignedUrlResponse(
        String url,
        int expiresInSeconds
) {}
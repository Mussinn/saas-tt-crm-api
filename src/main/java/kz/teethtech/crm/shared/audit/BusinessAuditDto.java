package kz.teethtech.crm.shared.audit;

import java.time.ZonedDateTime;
import java.util.UUID;

public record BusinessAuditDto(UUID id, ZonedDateTime occurredAt, UUID actorUserId, String actorEmail,
                               String action, String resourceType, String resourceId, String httpMethod,
                               String requestPath, String requestId, String ipAddress, boolean success,
                               String errorCode, String metadata) {
    static BusinessAuditDto from(BusinessAuditEvent e) {
        return new BusinessAuditDto(e.getId(), e.getOccurredAt(), e.getActorUserId(), e.getActorEmail(),
                e.getAction(), e.getResourceType(), e.getResourceId(), e.getHttpMethod(), e.getRequestPath(),
                e.getRequestId(), e.getIpAddress(), e.isSuccess(), e.getErrorCode(), e.getMetadata());
    }
}

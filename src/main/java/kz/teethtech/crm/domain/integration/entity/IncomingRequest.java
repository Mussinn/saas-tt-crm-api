package kz.teethtech.crm.domain.integration.entity;

import jakarta.persistence.*;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.order.entity.Order;
import kz.teethtech.crm.shared.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.time.ZonedDateTime;

@Entity @Table(name = "t_incoming_requests") @Getter @Setter
public class IncomingRequest extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "source_code") private IntegrationSource source;
    @Column(name = "external_id", nullable = false) private String externalId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "status_code") private IncomingRequestStatus status;
    private String customerName;
    private String phone;
    private String username;
    @Column(nullable = false, columnDefinition = "text") private String message;
    private String clinicName;
    private String doctorName;
    private String patientName;
    private String workTypeText;
    private ZonedDateTime desiredDeadline;
    private ZonedDateTime externalCreatedAt;
    @Column(columnDefinition = "text") private String rawPayload;
    @Column(columnDefinition = "text") private String dispatcherComment;
    @Column(columnDefinition = "text") private String rejectionReason;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "processed_by") private User processedBy;
    private ZonedDateTime processedAt;
    @OneToOne(fetch = FetchType.LAZY) @JoinColumn(name = "created_order_id") private Order createdOrder;
}

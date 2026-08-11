package kz.teethtech.crm.domain.integration.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "t_incoming_request_statuses") @Getter @Setter
public class IncomingRequestStatus {
    @Id @Column(length = 32) private String code;
    @Column(nullable = false) private String name;
    @Column(name = "is_initial", nullable = false) private boolean initial;
    @Column(name = "is_in_review", nullable = false) private boolean inReview;
    @Column(name = "is_accepted", nullable = false) private boolean accepted;
    @Column(name = "is_rejected", nullable = false) private boolean rejected;
    @Column(name = "is_terminal", nullable = false) private boolean terminal;
    @Column(name = "is_active", nullable = false) private boolean active;
}

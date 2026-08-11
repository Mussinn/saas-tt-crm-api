package kz.teethtech.crm.domain.order.entity;

import jakarta.persistence.*;
import kz.teethtech.crm.domain.clinic.entity.ClinicUserCard;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.shared.entity.SoftDeleteBaseEntity;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

// Order.java
@Entity
@Table(name = "t_orders")
@Getter
@Setter
public class Order extends SoftDeleteBaseEntity {

    @Column(name = "order_number", unique = true)
    private String orderNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_card_id", nullable = false)
    private ClinicUserCard patientCard;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "doctor_card_id", nullable = false)
    private ClinicUserCard doctorCard;

    private LocalDate deadline;

    @Column(name = "completed_at")
    private OffsetDateTime completedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cad_cam_operator_id")
    private User cadCamOperator;

    private String comment;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "total_amount")
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "paid_amount", nullable = false)
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderTask> tasks = new ArrayList<>();
}

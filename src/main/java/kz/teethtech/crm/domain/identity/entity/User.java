package kz.teethtech.crm.domain.identity.entity;

import jakarta.persistence.*;
import kz.teethtech.crm.domain.identity.enums.UserStatusEnum;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.shared.entity.SoftDeleteBaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.util.HashSet;
import java.util.Set;
import java.time.ZonedDateTime;

@Entity
@Table(name = "t_users")
@Getter @Setter
public class User extends SoftDeleteBaseEntity {

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String name;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private UserStatusEnum status = UserStatusEnum.ACTIVE;

    @Column(name = "failed_login_attempts", nullable = false)
    private Integer failedLoginAttempts = 0;

    @Column(name = "locked_until")
    private ZonedDateTime lockedUntil;

    @Column(name = "credentials_changed_at")
    private ZonedDateTime credentialsChangedAt;

    @ManyToMany(fetch = FetchType.EAGER) // EAGER полезен для безопасности, чтобы сразу достать роли
    @JoinTable(
            name = "t_user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Role> roles = new HashSet<>();

    @OneToMany(mappedBy = "dentalTechnician")
    private Set<OrderTask> assignedTasks = new HashSet<>();

}

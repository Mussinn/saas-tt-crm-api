package kz.teethtech.crm.domain.note.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.shared.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import java.time.ZonedDateTime;

@Entity
@Table(name = "t_personal_notes")
@Getter
@Setter
public class PersonalNote extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(length = 120)
    private String title;

    @Column(length = 5000)
    private String content;

    @Column(name = "expires_at", nullable = false)
    private ZonedDateTime expiresAt;
}

package kz.teethtech.crm.domain.notification.entity;

import jakarta.persistence.*;
import kz.teethtech.crm.domain.identity.entity.User;
import lombok.Getter;
import lombok.Setter;
import java.time.ZonedDateTime;
import java.util.UUID;

@Entity @Table(name="t_notifications") @Getter @Setter
public class Notification {
 @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id") private User user;
 @Column(nullable=false,length=64) private String type;
 @Column(nullable=false) private String title;
 @Column(nullable=false,columnDefinition="TEXT") private String message;
 @Column(name="resource_type",length=64) private String resourceType;
 @Column(name="resource_id") private UUID resourceId;
 @Column(name="read_at") private ZonedDateTime readAt;
 @Column(name="created_at",nullable=false,updatable=false) private ZonedDateTime createdAt;
 @PrePersist void init(){if(createdAt==null)createdAt=ZonedDateTime.now();}
}

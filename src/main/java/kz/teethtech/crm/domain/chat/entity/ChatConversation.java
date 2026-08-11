package kz.teethtech.crm.domain.chat.entity;

import jakarta.persistence.*;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.shared.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "t_chat_conversations")
@Getter @Setter
public class ChatConversation extends BaseEntity {
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16)
    private ConversationType type;
    @Column(length = 150) private String title;
    @Column(name = "direct_key", length = 80, unique = true) private String directKey;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "created_by")
    private User createdBy;
}

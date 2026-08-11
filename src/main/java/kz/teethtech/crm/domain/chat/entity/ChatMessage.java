package kz.teethtech.crm.domain.chat.entity;

import jakarta.persistence.*;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.shared.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.time.ZonedDateTime;

@Entity @Table(name = "t_chat_messages")
@Getter @Setter
public class ChatMessage extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "conversation_id")
    private ChatConversation conversation;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "sender_id")
    private User sender;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "reply_to_id")
    private ChatMessage replyTo;
    @Column(length = 4000) private String text;
    @Column(name = "edited_at") private ZonedDateTime editedAt;
    @Column(name = "deleted_at") private ZonedDateTime deletedAt;
}

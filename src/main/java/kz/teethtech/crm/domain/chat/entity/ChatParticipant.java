package kz.teethtech.crm.domain.chat.entity;

import jakarta.persistence.*;
import kz.teethtech.crm.domain.identity.entity.User;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import java.time.ZonedDateTime;

@Entity @Table(name = "t_chat_participants") @IdClass(ChatParticipantId.class)
@Getter @Setter
public class ChatParticipant {
    @Id @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "conversation_id")
    private ChatConversation conversation;
    @Id @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id")
    private User user;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16)
    private ParticipantRole role;
    @CreationTimestamp @Column(name = "joined_at", nullable = false, updatable = false)
    private ZonedDateTime joinedAt;
    @Column(name = "last_read_at") private ZonedDateTime lastReadAt;
}

package kz.teethtech.crm.domain.chat.repository;

import kz.teethtech.crm.domain.chat.entity.ChatConversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChatConversationRepository extends JpaRepository<ChatConversation, UUID> {
    Optional<ChatConversation> findByDirectKey(String directKey);

    interface SummaryRow {
        UUID getId();
        String getType();
        String getTitle();
        String getLastMessage();
        Instant getLastMessageAt();
        long getUnreadCount();
    }

    @Query(value = """
        SELECT c.id, c.type,
               COALESCE(c.title, other_user.name) AS title,
               last_message.text AS last_message,
               last_message.created_at AS last_message_at,
               (SELECT COUNT(*) FROM t_chat_messages unread
                 WHERE unread.conversation_id = c.id
                   AND unread.sender_id <> :userId
                   AND unread.created_at > COALESCE(me.last_read_at, me.joined_at)) AS unread_count
          FROM t_chat_participants me
          JOIN t_chat_conversations c ON c.id = me.conversation_id
          LEFT JOIN LATERAL (
              SELECT m.text, m.created_at FROM t_chat_messages m
               WHERE m.conversation_id = c.id ORDER BY m.created_at DESC, m.id DESC LIMIT 1
          ) last_message ON TRUE
          LEFT JOIN LATERAL (
              SELECT u.name FROM t_chat_participants p JOIN t_users u ON u.id = p.user_id
               WHERE p.conversation_id = c.id AND p.user_id <> :userId LIMIT 1
          ) other_user ON c.type = 'DIRECT'
         WHERE me.user_id = :userId
         ORDER BY COALESCE(last_message.created_at, c.created_at) DESC
        """, nativeQuery = true)
    List<SummaryRow> findSummaries(@Param("userId") UUID userId);
}

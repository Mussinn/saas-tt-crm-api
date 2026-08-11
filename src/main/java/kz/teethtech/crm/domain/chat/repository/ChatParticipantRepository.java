package kz.teethtech.crm.domain.chat.repository;

import kz.teethtech.crm.domain.chat.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.ZonedDateTime;
import java.util.*;

public interface ChatParticipantRepository extends JpaRepository<ChatParticipant, ChatParticipantId> {
    boolean existsByConversation_IdAndUser_Id(UUID conversationId, UUID userId);

    @Query("select p.user.id from ChatParticipant p where p.conversation.id = :conversationId")
    List<UUID> findUserIds(@Param("conversationId") UUID conversationId);

    @Query("select u.email from ChatParticipant p join p.user u where p.conversation.id = :conversationId")
    List<String> findUserEmails(@Param("conversationId") UUID conversationId);

    @EntityGraph(attributePaths = "user")
    List<ChatParticipant> findByConversation_IdOrderByJoinedAtAsc(UUID conversationId);

    Optional<ChatParticipant> findByConversation_IdAndUser_Id(UUID conversationId, UUID userId);

    void deleteByConversation_IdAndUser_Id(UUID conversationId, UUID userId);

    @Modifying
    @Query("update ChatParticipant p set p.lastReadAt = :readAt where p.conversation.id = :conversationId and p.user.id = :userId")
    int markRead(@Param("conversationId") UUID conversationId, @Param("userId") UUID userId,
                 @Param("readAt") ZonedDateTime readAt);
}

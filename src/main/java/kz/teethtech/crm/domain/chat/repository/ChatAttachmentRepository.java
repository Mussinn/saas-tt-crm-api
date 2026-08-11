package kz.teethtech.crm.domain.chat.repository;

import kz.teethtech.crm.domain.chat.entity.ChatAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface ChatAttachmentRepository extends JpaRepository<ChatAttachment, UUID> {
    List<ChatAttachment> findByMessage_IdIn(Collection<UUID> messageIds);
    Optional<ChatAttachment> findByIdAndMessage_Conversation_Id(UUID id, UUID conversationId);
}

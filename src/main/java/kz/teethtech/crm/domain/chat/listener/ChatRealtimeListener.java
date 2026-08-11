package kz.teethtech.crm.domain.chat.listener;

import kz.teethtech.crm.domain.chat.dto.ChatEvent;
import kz.teethtech.crm.domain.chat.repository.ChatParticipantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.user.SimpUserRegistry;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.*;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(prefix = "app.websocket", name = "enabled", havingValue = "true")
public class ChatRealtimeListener {
    private final SimpMessagingTemplate messaging;
    private final ChatParticipantRepository participants;
    private final SimpUserRegistry userRegistry;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onChatEvent(ChatEvent event) {
        List<UUID> recipients = participants.findUserIds(event.conversationId());
        if (recipients.isEmpty()) {
            log.warn("CHAT_WS_NO_RECIPIENTS eventType={} conversationId={}",
                    event.type(), event.conversationId());
            return;
        }

        int connected = 0;
        int dispatched = 0;
        int failed = 0;
        for (UUID recipientId : recipients) {
            String recipient = recipientId.toString();
            boolean online = userRegistry.getUser(recipient) != null;
            if (online) connected++;
            try {
                messaging.convertAndSendToUser(recipient, "/queue/chat", event);
                dispatched++;
                log.debug("CHAT_WS_DISPATCH recipient={} connected={} eventType={} conversationId={} messageId={}",
                        recipient, online, event.type(), event.conversationId(), messageId(event));
            } catch (RuntimeException exception) {
                failed++;
                log.error("CHAT_WS_DISPATCH_FAILED recipient={} connected={} eventType={} conversationId={} messageId={}",
                        recipient, online, event.type(), event.conversationId(), messageId(event), exception);
            }
        }

        log.info("CHAT_WS_DISPATCHED eventType={} conversationId={} messageId={} recipients={} connected={} dispatched={} failed={}",
                event.type(), event.conversationId(), messageId(event), recipients.size(), connected, dispatched, failed);
        if (connected == 0 && !userRegistry.getUsers().isEmpty()) {
            log.warn("CHAT_WS_ROUTING_MISMATCH expectedUserIds={} registeredPrincipals={}",
                    recipients, userRegistry.getUsers().stream().map(user -> user.getName()).toList());
        }
    }

    private Object messageId(ChatEvent event) {
        return event.message() == null ? null : event.message().id();
    }
}

package kz.teethtech.crm.domain.chat.controller;

import jakarta.validation.Valid;
import kz.teethtech.crm.domain.chat.dto.*;
import kz.teethtech.crm.domain.chat.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.*;
import org.springframework.stereotype.Controller;
import java.security.Principal;
import java.util.UUID;

@Controller @RequiredArgsConstructor
public class ChatWebSocketController {
    private final ChatService chats;

    @MessageMapping("/chats/{conversationId}/messages")
    public void send(@DestinationVariable UUID conversationId, @Valid SendMessageRequest request, Principal principal) {
        chats.send(userId(principal), conversationId, request);
    }

    @MessageMapping("/chats/{conversationId}/read")
    public void read(@DestinationVariable UUID conversationId, Principal principal) {
        chats.markRead(userId(principal), conversationId);
    }

    private UUID userId(Principal principal) {
        return UUID.fromString(principal.getName());
    }
}

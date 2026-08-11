package kz.teethtech.crm.domain.chat.service;

import kz.teethtech.crm.domain.chat.dto.ChatEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component @RequiredArgsConstructor
public class ChatEventPublisher {
    private final ApplicationEventPublisher publisher;
    public void publish(ChatEvent event) { publisher.publishEvent(event); }
}

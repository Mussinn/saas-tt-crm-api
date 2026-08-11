package kz.teethtech.crm.config;

import kz.teethtech.crm.infrastructure.security.CustomUserDetailsService;
import kz.teethtech.crm.infrastructure.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import kz.teethtech.crm.infrastructure.security.CustomUserDetails;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.*;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(prefix = "app.websocket", name = "enabled", havingValue = "true")
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final JwtUtil jwtUtil;
    private final CustomUserDetailsService userDetailsService;
    private final CorsProperties corsProperties;

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // Включаем простой брокер сообщений для рассылки клиентам
        config.enableSimpleBroker("/topic", "/queue");
        config.setApplicationDestinationPrefixes("/app");
        config.setUserDestinationPrefix("/user");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws-crm")
                .setAllowedOrigins(corsProperties.getAllowedOrigins().toArray(String[]::new))
                .withSockJS();
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                if (accessor == null) {
                    return message;
                }
                if (StompCommand.CONNECT.equals(accessor.getCommand())) {
                    String authorization = accessor.getFirstNativeHeader("Authorization");
                    if (authorization == null || !authorization.startsWith("Bearer ")) {
                        throw new IllegalArgumentException("Для WebSocket требуется Bearer JWT");
                    }

                    String token = authorization.substring(7);
                    if (!jwtUtil.validateToken(token)) {
                        throw new IllegalArgumentException("Недействительный WebSocket JWT");
                    }

                    UserDetails loadedUser = userDetailsService.loadUserByUsername(jwtUtil.extractUsername(token));
                    CustomUserDetails user = (CustomUserDetails) loadedUser;
                    // Для персональных STOMP-очередей используем неизменяемый UUID, а не email.
                    // Этот же ключ применяется в ChatRealtimeListener.convertAndSendToUser().
                    accessor.setUser(new UsernamePasswordAuthenticationToken(
                            user.getId().toString(), null, user.getAuthorities()));
                    log.info("WS_CONNECT_AUTHENTICATED userId={} sessionId={}",
                            user.getId(), accessor.getSessionId());
                }
                return message;
            }
        });
    }
}

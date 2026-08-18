package com.saathi.presence.config;

import com.saathi.auth.security.JwtTokenProvider;
import com.saathi.presence.service.PresenceService;
import com.saathi.user.entity.User;
import com.saathi.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class WebSocketAuthChannelInterceptor implements ChannelInterceptor {

    private static final Logger log = LoggerFactory.getLogger(WebSocketAuthChannelInterceptor.class);

    private final JwtTokenProvider jwtTokenProvider;
    private final UserRepository userRepository;
    private final PresenceService presenceService;

    public WebSocketAuthChannelInterceptor(
            JwtTokenProvider jwtTokenProvider,
            UserRepository userRepository,
            @Lazy PresenceService presenceService) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.userRepository = userRepository;
        this.presenceService = presenceService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            String authHeader = accessor.getFirstNativeHeader("Authorization");
            String token = null;

            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                token = authHeader.substring(7);
            } else {
                // Check query params if any
                String tokenParam = accessor.getFirstNativeHeader("token");
                if (tokenParam != null && !tokenParam.isBlank()) {
                    token = tokenParam;
                }
            }

            if (token != null && jwtTokenProvider.validateToken(token)) {
                try {
                    UUID userId = jwtTokenProvider.getUserIdFromToken(token);
                    User user = userRepository.findById(userId).orElse(null);

                    if (user != null) {
                        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                                user,
                                null,
                                List.of(new SimpleGrantedAuthority(user.getRole().name()))
                        );
                        accessor.setUser(auth);
                        presenceService.setUserOnline(user);
                        log.info("WebSocket authenticated user: {} ({})", user.getDisplayName(), user.getId());
                    }
                } catch (Exception e) {
                    log.warn("WebSocket authentication error: {}", e.getMessage());
                }
            }
        } else if (accessor != null && StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            String destination = accessor.getDestination();
            if (destination != null && (destination.startsWith("/user/") || destination.startsWith("/topic/shared-sessions/"))) {
                if (accessor.getUser() == null) {
                    log.warn("Unauthorized WebSocket SUBSCRIBE attempt to destination: {}", destination);
                    throw new org.springframework.security.access.AccessDeniedException("Authentication required to subscribe to private destinations");
                }
            }
        } else if (accessor != null && StompCommand.DISCONNECT.equals(accessor.getCommand())) {
            if (accessor.getUser() instanceof UsernamePasswordAuthenticationToken auth && auth.getPrincipal() instanceof User user) {
                presenceService.setUserOffline(user);
                log.info("WebSocket disconnected user: {} ({})", user.getDisplayName(), user.getId());
            }
        }

        return message;
    }
}

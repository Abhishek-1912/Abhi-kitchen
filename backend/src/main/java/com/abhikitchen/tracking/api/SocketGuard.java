package com.abhikitchen.tracking.api;

import com.abhikitchen.auth.service.TokenService;
import com.abhikitchen.tracking.service.TrackingService;
import com.abhikitchen.tracking.service.TrackingTopics;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

/**
 * Who may hear what. The token is checked on CONNECT, the right to a topic on SUBSCRIBE, and again before
 * every message goes out, so a partner taken off a delivery or a deactivated account stops hearing it.
 */
@Component
class SocketGuard {

    private final TokenService tokens;
    private final ObjectProvider<TrackingService> tracking;
    private final Map<String, UUID> sessions = new ConcurrentHashMap<>();

    SocketGuard(TokenService tokens, ObjectProvider<TrackingService> tracking) {
        this.tokens = tokens;
        this.tracking = tracking;
    }

    ChannelInterceptor inbound() {
        return new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor frame =
                        MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                if (frame == null || frame.getCommand() == null) {
                    return message;
                }
                StompCommand command = frame.getCommand();
                if (command == StompCommand.CONNECT || command == StompCommand.STOMP) {
                    sessions.put(frame.getSessionId(), signedIn(frame.getFirstNativeHeader("Authorization")));
                } else if (command == StompCommand.SUBSCRIBE) {
                    if (!allowed(frame.getSessionId(), frame.getDestination())) {
                        throw new MessagingException("You may not listen to that");
                    }
                } else if (command != StompCommand.UNSUBSCRIBE && command != StompCommand.DISCONNECT) {
                    throw new MessagingException("This connection is for listening only");
                }
                return message;
            }
        };
    }

    ChannelInterceptor outbound() {
        return new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                SimpMessageHeaderAccessor headers = SimpMessageHeaderAccessor.wrap(message);
                if (headers.getMessageType() != SimpMessageType.MESSAGE) {
                    return message;
                }
                return allowed(headers.getSessionId(), headers.getDestination()) ? message : null;
            }
        };
    }

    @EventListener
    void onDisconnect(SessionDisconnectEvent event) {
        sessions.remove(event.getSessionId());
    }

    private UUID signedIn(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new MessagingException("Please sign in");
        }
        try {
            return UUID.fromString(tokens.accessTokenDecoder().decode(authorization.substring(7)).getSubject());
        } catch (JwtException e) {
            throw new MessagingException("Please sign in");
        }
    }

    private boolean allowed(String sessionId, String destination) {
        UUID viewer = sessionId == null ? null : sessions.get(sessionId);
        if (viewer == null) {
            return false;
        }
        TrackingService service = tracking.getObject();
        if (TrackingTopics.KITCHEN.equals(destination)) {
            return service.maySeeKitchenBoard(viewer);
        }
        return TrackingTopics.orderOf(destination).map(order -> service.maySee(viewer, order)).orElse(false);
    }
}

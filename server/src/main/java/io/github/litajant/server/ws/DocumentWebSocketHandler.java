package io.github.litajant.server.ws;

import io.github.litajant.server.document.DocumentRegistry;
import io.github.litajant.server.document.DocumentRoom;
import io.github.litajant.server.protocol.ClientMessage;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Component
public class DocumentWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(DocumentWebSocketHandler.class);
    private static final String SITE_ID = "siteId";
    private static final String ROOM = "room";

    private final DocumentRegistry registry;
    private final JsonMapper mapper;

    public DocumentWebSocketHandler(DocumentRegistry registry, JsonMapper mapper) {
        this.registry = registry;
        this.mapper = mapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Optional<DocumentRoom> room = registry.find(documentIdFrom(session));
        if (room.isEmpty()) {
            session.close(CloseStatus.POLICY_VIOLATION.withReason("Unknown document"));
            return;
        }
        String siteId = UUID.randomUUID().toString();
        remember(session, siteId, room.get());
        room.get().join(new WebSocketConnection(siteId, session, mapper));
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String siteId = Objects.requireNonNull(siteIdOf(session));
        DocumentRoom room = Objects.requireNonNull(roomOf(session));
        try {
            ClientMessage clientMessage = mapper.readValue(message.getPayload(), ClientMessage.class);
            switch (clientMessage) {
                case ClientMessage.Op op -> room.receive(siteId, op.op().toDomain());
            }
        } catch (JacksonException | IllegalArgumentException e) {
            log.warn("Rejected message from {}: {}", siteId, e.getMessage());
            session.close(CloseStatus.BAD_DATA);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String siteId = siteIdOf(session);
        DocumentRoom room = roomOf(session);

        if (siteId != null && room != null)
            room.leave(siteId);
    }

    private static String documentIdFrom(WebSocketSession session) {
        String path = Objects.requireNonNull(session.getUri()).getPath();
        return path.substring(path.lastIndexOf('/') + 1);
    }

    private static @Nullable String siteIdOf(WebSocketSession session) {
        return (String) session.getAttributes().get(SITE_ID);
    }

    private static @Nullable DocumentRoom roomOf(WebSocketSession session) {
        return (DocumentRoom) session.getAttributes().get(ROOM);
    }

    private static void remember(WebSocketSession session, String siteId, DocumentRoom room) {
        session.getAttributes().put(SITE_ID, siteId);
        session.getAttributes().put(ROOM, room);
    }
}
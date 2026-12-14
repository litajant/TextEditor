package io.github.litajant.server.ws;

import io.github.litajant.server.document.ClientConnection;
import io.github.litajant.server.document.ServerMessage;
import io.github.litajant.server.protocol.ServerMessageDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

/** Most między pokojem a prawdziwym połączeniem WebSocket. */
class WebSocketConnection implements ClientConnection {

    private static final Logger log = LoggerFactory.getLogger(WebSocketConnection.class);

    private final String siteId;
    private final WebSocketSession session;
    private final JsonMapper mapper;

    WebSocketConnection(String siteId, WebSocketSession session, JsonMapper mapper) {
        this.siteId = siteId;
        this.session = session;
        this.mapper = mapper;
    }

    @Override
    public String siteId() {
        return siteId;
    }

    @Override
    public void send(ServerMessage message) {
        if (!session.isOpen())
            return;
        String json = mapper.writeValueAsString(ServerMessageDto.from(message));
        try {
            session.sendMessage(new TextMessage(json));
        } catch (IOException e) {
            // Nie rzucamy dalej: jeden zerwany klient nie może zatrzymać
            // rozsyłania do pozostałych. Spring zaraz sam zamknie to połączenie.
            log.warn("Failed to send message to {}", siteId, e);
        }
    }
}
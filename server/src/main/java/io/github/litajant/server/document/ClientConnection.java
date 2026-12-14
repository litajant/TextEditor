package io.github.litajant.server.document;

public interface ClientConnection {
    String siteId();
    void send(ServerMessage message);
}
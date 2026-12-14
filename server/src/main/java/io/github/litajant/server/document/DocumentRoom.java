package io.github.litajant.server.document;

import io.github.litajant.core.Operation;
import io.github.litajant.core.RgaDocument;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DocumentRoom {

    private final String documentId;
    private final RgaDocument document = new RgaDocument("server");
    private final List<Operation> history = new ArrayList<>();
    private final Map<String, ClientConnection> clients = new LinkedHashMap<>();

    public DocumentRoom(String documentId) {
        this.documentId = documentId;
    }

    public synchronized void join(ClientConnection client) {
        clients.put(client.siteId(), client);
        client.send(new ServerMessage.Init(client.siteId(), List.copyOf(history)));
    }

    public synchronized void leave(String siteId) {
        clients.remove(siteId);
    }

    public synchronized void receive(String fromSiteId, Operation op) {
        if (!clients.containsKey(fromSiteId))
            throw new IllegalArgumentException("Unknown client: " + fromSiteId);

        if (op instanceof Operation.Insert insert && !insert.id().siteId().equals(fromSiteId))
            throw new IllegalArgumentException("Client " + fromSiteId + " tried to insert with foreign id " + insert.id());

        document.applyRemote(op);
        history.add(op);
        for (ClientConnection client : clients.values()) {
            if (!client.siteId().equals(fromSiteId))
                client.send(new ServerMessage.RemoteOperation(op));
        }
    }

    public synchronized String text() {
        return document.getText();
    }

    public synchronized int clientCount() {
        return clients.size();
    }

    public String documentId() {
        return documentId;
    }
}
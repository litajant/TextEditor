package io.github.litajant.server.document;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class DocumentRegistry {

    private final Map<String, DocumentRoom> rooms = new ConcurrentHashMap<>();

    public DocumentRoom create() {
        String id = UUID.randomUUID().toString();
        DocumentRoom room = new DocumentRoom(id);
        rooms.put(id, room);
        return room;
    }

    public Optional<DocumentRoom> find(String documentId) {
        return Optional.ofNullable(rooms.get(documentId));
    }
}
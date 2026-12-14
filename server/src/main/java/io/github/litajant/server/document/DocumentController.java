package io.github.litajant.server.document;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentRegistry registry;

    public DocumentController(DocumentRegistry registry) {
        this.registry = registry;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedDocument create() {
        return new CreatedDocument(registry.create().documentId());
    }

    @GetMapping("/{id}")
    public DocumentView get(@PathVariable String id) {
        DocumentRoom room = registry.find(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return new DocumentView(room.documentId(), room.text(), room.clientCount());
    }

    record CreatedDocument(String id) {}

    record DocumentView(String id, String text, int connectedClients) {}
}
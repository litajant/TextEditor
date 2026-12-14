package io.github.litajant.server.document;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DocumentRegistryTest {

    @Test
    void createdDocumentCanBeFound() {
        var registry = new DocumentRegistry();
        var room = registry.create();

        assertSame(room, registry.find(room.documentId()).orElseThrow());
    }

    @Test
    void unknownDocumentIsNotFound() {
        assertTrue(new DocumentRegistry().find("nope").isEmpty());
    }

    @Test
    void eachDocumentGetsUniqueId() {
        var registry = new DocumentRegistry();
        assertNotEquals(registry.create().documentId(), registry.create().documentId());
    }
}
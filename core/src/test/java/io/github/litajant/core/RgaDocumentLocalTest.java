package io.github.litajant.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RgaDocumentLocalTest {

    @Test
    void localInsertsBuildText() {
        var doc = new RgaDocument("A");
        doc.insertLocal(0, 'a');
        doc.insertLocal(1, 'c');
        doc.insertLocal(1, 'b');
        assertEquals("abc", doc.getText());
    }

    @Test
    void localInsertAtBeginning() {
        var doc = new RgaDocument("A");
        doc.insertLocal(0, 'b');
        doc.insertLocal(0, 'a');
        assertEquals("ab", doc.getText());
    }

    @Test
    void localDeleteRemovesCharacter() {
        var doc = new RgaDocument("A");
        doc.insertLocal(0, 'a');
        doc.insertLocal(1, 'b');
        doc.insertLocal(2, 'c');
        doc.deleteLocal(1);
        assertEquals("ac", doc.getText());
    }

    @Test
    void visibleIndexSkipsDeletedCharacters() {
        var doc = new RgaDocument("A");
        doc.insertLocal(0, 'a');
        doc.insertLocal(1, 'b');
        doc.insertLocal(2, 'c');
        doc.deleteLocal(1);          // "ac"
        doc.insertLocal(1, 'X');     // między 'a' i 'c'
        doc.deleteLocal(2);          // usuwa 'c'
        assertEquals("aX", doc.getText());
    }

    @Test
    void localOperationsReplicateToOtherDocument() {
        var ola = new RgaDocument("Ola");
        var jan = new RgaDocument("Jan");

        List<Operation> ops = new ArrayList<>();
        ops.add(ola.insertLocal(0, 'H'));
        ops.add(ola.insertLocal(1, 'i'));
        ops.add(ola.insertLocal(2, '!'));
        ops.add(ola.deleteLocal(2));

        ops.forEach(jan::applyRemote);

        assertEquals("Hi", ola.getText());
        assertEquals("Hi", jan.getText());
    }

    @Test
    void concurrentLocalEditsConverge() {
        var ola = new RgaDocument("Ola");
        var jan = new RgaDocument("Jan");

        jan.applyRemote(ola.insertLocal(0, 'H'));

        // jednocześnie, zanim zobaczą swoje zmiany:
        var fromOla = ola.insertLocal(1, 'a');
        var fromJan = jan.insertLocal(1, 'o');

        ola.applyRemote(fromJan);
        jan.applyRemote(fromOla);

        assertEquals(ola.getText(), jan.getText());
        assertEquals("Hao", ola.getText());
    }

    @Test
    void remoteInsertAfterDeletedCharacterStillWorks() {
        var ola = new RgaDocument("Ola");
        var jan = new RgaDocument("Jan");

        var a = ola.insertLocal(0, 'a');
        var b = ola.insertLocal(1, 'b');
        jan.applyRemote(a);
        jan.applyRemote(b);

        var delete = ola.deleteLocal(1);      // Ola usuwa 'b'
        var x = jan.insertLocal(2, 'x');      // Jan w tym samym czasie dopisuje 'x' za 'b'

        ola.applyRemote(x);
        jan.applyRemote(delete);

        assertEquals("ax", ola.getText());
        assertEquals("ax", jan.getText());
    }

    @Test
    void clockAdvancesPastRemoteCounters() {
        var doc = new RgaDocument("A");
        doc.applyRemote(new Operation.Insert(new CharId(10, "B"), CharId.ROOT, 'x'));

        var op = doc.insertLocal(1, 'y');

        assertEquals(11, op.id().counter());
    }

    @Test
    void invalidIndexThrows() {
        var doc = new RgaDocument("A");
        assertThrows(IndexOutOfBoundsException.class, () -> doc.insertLocal(1, 'x'));
        assertThrows(IndexOutOfBoundsException.class, () -> doc.deleteLocal(0));
    }
}
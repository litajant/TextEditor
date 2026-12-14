package io.github.litajant.server.document;

import io.github.litajant.core.CharId;
import io.github.litajant.core.Operation;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DocumentRoomTest {

    @Test
    void joiningClientReceivesInitWithItsSiteIdAndEmptyHistory() {
        var room = new DocumentRoom("doc-1");
        var ola = new FakeConnection("ola");

        room.join(ola);

        assertEquals(1, room.clientCount());
        assertEquals(List.of(new ServerMessage.Init("ola", List.of())), ola.received);
    }

    @Test
    void operationIsBroadcastToOthersButNotToSender() {
        var room = new DocumentRoom("doc-1");
        var ola = new FakeConnection("ola");
        var jan = new FakeConnection("jan");
        room.join(ola);
        room.join(jan);

        var op = ola.document.insertLocal(0, 'H');
        room.receive("ola", op);

        assertEquals(List.of(op), jan.receivedOperations());
        assertEquals(List.of(), ola.receivedOperations());
        assertEquals("H", room.text());
    }

    @Test
    void lateJoinerReceivesFullHistoryAndSeesSameText() {
        var room = new DocumentRoom("doc-1");
        var ola = new FakeConnection("ola");
        room.join(ola);

        room.receive("ola", ola.document.insertLocal(0, 'H'));
        room.receive("ola", ola.document.insertLocal(1, 'i'));
        room.receive("ola", ola.document.insertLocal(2, '!'));
        room.receive("ola", ola.document.deleteLocal(2));

        var jan = new FakeConnection("jan");
        room.join(jan);

        assertEquals("Hi", jan.document.getText());
        assertEquals("Hi", room.text());
    }

    @Test
    void clientWhoLeftReceivesNothingMore() {
        var room = new DocumentRoom("doc-1");
        var ola = new FakeConnection("ola");
        var jan = new FakeConnection("jan");
        room.join(ola);
        room.join(jan);

        room.leave("jan");
        room.receive("ola", ola.document.insertLocal(0, 'x'));

        assertEquals(1, room.clientCount());
        assertEquals(List.of(), jan.receivedOperations());
    }

    @Test
    void insertWithSomeoneElsesSiteIdIsRejected() {
        var room = new DocumentRoom("doc-1");
        room.join(new FakeConnection("ola"));
        room.join(new FakeConnection("jan"));

        var forged = new Operation.Insert(new CharId(1, "jan"), CharId.ROOT, 'x');

        assertThrows(IllegalArgumentException.class, () -> room.receive("ola", forged));
        assertEquals("", room.text());
    }

    @Test
    void operationFromUnknownClientIsRejected() {
        var room = new DocumentRoom("doc-1");
        var op = new Operation.Insert(new CharId(1, "ghost"), CharId.ROOT, 'x');

        assertThrows(IllegalArgumentException.class, () -> room.receive("ghost", op));
    }

    @Test
    void concurrentEditsThroughServerConverge() {
        var room = new DocumentRoom("doc-1");
        var ola = new FakeConnection("ola");
        var jan = new FakeConnection("jan");
        room.join(ola);
        room.join(jan);

        room.receive("ola", ola.document.insertLocal(0, 'H'));

        // Oboje piszą "jednocześnie": każde tworzy operację, zanim zobaczy cudzą.
        var fromOla = ola.document.insertLocal(1, 'a');
        var fromJan = jan.document.insertLocal(1, 'o');
        room.receive("ola", fromOla);
        room.receive("jan", fromJan);

        assertEquals(room.text(), ola.document.getText());
        assertEquals(room.text(), jan.document.getText());
    }
}
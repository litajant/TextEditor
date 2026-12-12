package io.github.litajant.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RgaDocumentCausalityTest {

    @Test
    void insertWaitsUntilItsParentArrives() {
        var ola = new RgaDocument("Ola");
        var jan = new RgaDocument("Jan");
        var h = ola.insertLocal(0, 'H');
        var i = ola.insertLocal(1, 'i');

        jan.applyRemote(i);                    // rodzic 'H' jeszcze nie dotarł
        assertEquals("", jan.getText());
        assertEquals(1, jan.pendingCount());

        jan.applyRemote(h);                    // teraz 'i' może wskoczyć na miejsce
        assertEquals("Hi", jan.getText());
        assertEquals(0, jan.pendingCount());
    }

    @Test
    void deleteWaitsUntilItsTargetArrives() {
        var ola = new RgaDocument("Ola");
        var jan = new RgaDocument("Jan");
        var a = ola.insertLocal(0, 'a');
        var b = ola.insertLocal(1, 'b');
        var deleteB = ola.deleteLocal(1);

        jan.applyRemote(deleteB);              // usunięcie znaku, którego Jan jeszcze nie ma
        jan.applyRemote(a);
        assertEquals("a", jan.getText());
        assertEquals(1, jan.pendingCount());

        jan.applyRemote(b);                    // 'b' przychodzi i od razu zostaje usunięte
        assertEquals("a", jan.getText());
        assertEquals(0, jan.pendingCount());
    }

    @Test
    void chainOfWaitingOperationsResolvesAtOnce() {
        var ola = new RgaDocument("Ola");
        var jan = new RgaDocument("Jan");

        List<Operation> ops = new ArrayList<>();
        ops.add(ola.insertLocal(0, 'a'));
        ops.add(ola.insertLocal(1, 'b'));
        ops.add(ola.insertLocal(2, 'c'));
        ops.add(ola.insertLocal(3, 'd'));

        Collections.reverse(ops);              // d, c, b, a: najgorsza możliwa kolejność
        ops.forEach(jan::applyRemote);

        assertEquals("abcd", jan.getText());
        assertEquals(0, jan.pendingCount());
    }
}
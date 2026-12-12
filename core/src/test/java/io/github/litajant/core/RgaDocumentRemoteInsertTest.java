package io.github.litajant.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RgaDocumentRemoteInsertTest {

    private static CharId id(long counter, String site) {
        return new CharId(counter, site);
    }

    private static Operation insert(long counter, String site, CharId after, char value) {
        return new Operation.Insert(id(counter, site), after, value);
    }

    @Test
    void emptyDocumentHasEmptyText() {
        assertEquals("", new RgaDocument("X").getText());
    }

    @Test
    void sequentialInsertsBuildText() {
        var doc = new RgaDocument("X");
        doc.applyRemote(insert(1, "A", CharId.ROOT, 'H'));
        doc.applyRemote(insert(2, "A", id(1, "A"), 'i'));
        assertEquals("Hi", doc.getText());
    }

    @Test
    void newerInsertAtBeginningGoesBeforeExistingText() {
        var doc = new RgaDocument("X");
        doc.applyRemote(insert(1, "A", CharId.ROOT, 'H'));
        doc.applyRemote(insert(2, "A", id(1, "A"), 'i'));
        doc.applyRemote(insert(3, "A", CharId.ROOT, '!'));
        assertEquals("!Hi", doc.getText());
    }

    @Test
    void insertInTheMiddle() {
        var doc = new RgaDocument("X");
        doc.applyRemote(insert(1, "A", CharId.ROOT, 'A'));
        doc.applyRemote(insert(2, "A", id(1, "A"), 'C'));
        doc.applyRemote(insert(3, "A", id(1, "A"), 'B'));
        assertEquals("ABC", doc.getText());
    }

    @Test
    void concurrentInsertsConvergeRegardlessOfOrder() {
        var a = id(1, "Ola");
        var x = insert(3, "Ola", a, 'X');
        var y = insert(3, "Jan", a, 'Y');

        var replica1 = docWithAB();
        replica1.applyRemote(x);
        replica1.applyRemote(y);

        var replica2 = docWithAB();
        replica2.applyRemote(y);
        replica2.applyRemote(x);

        assertEquals("AXYB", replica1.getText());
        assertEquals("AXYB", replica2.getText());
    }

    @Test
    void concurrentInsertSkipsDescendantsOfNewerSibling() {
        var a = id(1, "Ola");
        var x = insert(3, "Ola", a, 'X');
        var z = insert(4, "Ola", id(3, "Ola"), 'Z'); // Ola dopisuje Z za X
        var y = insert(3, "Jan", a, 'Y');            // Jan współbieżnie wstawia Y za A

        var replica1 = docWithAB();
        replica1.applyRemote(x);
        replica1.applyRemote(z);
        replica1.applyRemote(y);

        var replica2 = docWithAB();
        replica2.applyRemote(y);
        replica2.applyRemote(x);
        replica2.applyRemote(z);

        assertEquals("AXZYB", replica1.getText());
        assertEquals("AXZYB", replica2.getText());
    }

    @Test
    void duplicateInsertIsIgnored() {
        var doc = new RgaDocument("X");
        var h = insert(1, "A", CharId.ROOT, 'H');
        var i = insert(2, "A", id(1, "A"), 'i');

        doc.applyRemote(h);
        doc.applyRemote(i);
        doc.applyRemote(h);   // ta sama operacja drugi raz
        doc.applyRemote(i);   // i jeszcze raz

        assertEquals("Hi", doc.getText());
    }

    private static RgaDocument docWithAB() {
        var doc = new RgaDocument("X");
        doc.applyRemote(insert(1, "Ola", CharId.ROOT, 'A'));
        doc.applyRemote(insert(2, "Ola", id(1, "Ola"), 'B'));
        return doc;
    }
}
package io.github.litajant.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CharIdTest {

    @Test
    void higherCounterIsGreater() {
        assertTrue(new CharId(5, "A").compareTo(new CharId(3, "B")) > 0);
        assertTrue(new CharId(3, "B").compareTo(new CharId(5, "A")) < 0);
    }

    @Test
    void sameCounterIsComparedBySiteId() {
        assertTrue(new CharId(3, "Ola").compareTo(new CharId(3, "Jan")) > 0);
        assertTrue(new CharId(3, "Jan").compareTo(new CharId(3, "Ola")) < 0);
    }

    @Test
    void identicalIdsAreEqual() {
        assertEquals(0, new CharId(3, "A").compareTo(new CharId(3, "A")));
    }

    @Test
    void rootIsSmallerThanAnyRealId() {
        assertTrue(CharId.ROOT.compareTo(new CharId(1, "A")) < 0);
    }
}
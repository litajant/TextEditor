package io.github.litajant.core;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class RgaConvergenceTest {

    private static final int STEPS = 80;

    @RepeatedTest(500)
    void allReplicasConvergeForAnyDeliveryOrder(RepetitionInfo info) {
        long seed = info.getCurrentRepetition();
        var random = new Random(seed);   // stały seed = każdy błąd da się odtworzyć

        var replicas = List.of(
                new RgaDocument("A"),
                new RgaDocument("B"),
                new RgaDocument("C"));
        List<Operation> allOps = new ArrayList<>();

        // 1. Losowa edycja: losowy użytkownik wstawia albo usuwa znak w losowym miejscu.
        for (int step = 0; step < STEPS; step++) {
            var doc = replicas.get(random.nextInt(replicas.size()));
            int length = doc.getText().length();

            if (length > 0 && random.nextInt(4) == 0) {
                allOps.add(doc.deleteLocal(random.nextInt(length)));
            } else {
                char c = (char) ('a' + random.nextInt(26));
                allOps.add(doc.insertLocal(random.nextInt(length + 1), c));
            }

            // Czasem ktoś się synchronizuje, żeby powstawały zarówno edycje
            // współbieżne, jak i takie, które "widzą" cudze zmiany.
            if (random.nextInt(5) == 0) {
                var other = replicas.get(random.nextInt(replicas.size()));
                allOps.forEach(other::applyRemote);
            }
        }

        // 2. Każdy dostaje wszystkie operacje w losowej kolejności.
        for (var doc : replicas) {
            deliverShuffled(doc, allOps, random);
        }

        // 3. Dodatkowo zupełnie nowa replika, która nie widziała niczego.
        var fresh = new RgaDocument("Z");
        deliverShuffled(fresh, allOps, random);

        // 4. Wszyscy muszą mieć ten sam tekst i pusty bufor.
        String expected = replicas.get(0).getText();
        for (var doc : replicas) {
            assertEquals(expected, doc.getText(), "seed = " + seed);
            assertEquals(0, doc.pendingCount(), "seed = " + seed);
        }
        assertEquals(expected, fresh.getText(), "seed = " + seed);
        assertEquals(0, fresh.pendingCount(), "seed = " + seed);
    }

    private static void deliverShuffled(RgaDocument doc, List<Operation> ops, Random random) {
        var shuffled = new ArrayList<>(ops);
        Collections.shuffle(shuffled, random);
        shuffled.forEach(doc::applyRemote);
    }
}
package io.github.litajant.core;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class RgaDocument {

    private final String siteId;
    private long clock = 0;
    private final List<Node> nodes = new ArrayList<>();

    private final List<Operation> pending = new ArrayList<>();

    private static final class Node {
        final CharId id;
        final char value;
        boolean deleted;

        Node(CharId id, char value) {
            this.id = id;
            this.value = value;
        }
    }

    public RgaDocument(String siteId) {
        this.siteId = siteId;
        Node root = new Node(CharId.ROOT, '\0');
        nodes.add(root);
    }

    private void apply(Operation op) {
        switch (op) {
            case Operation.Insert insert -> applyInsert(insert);
            case Operation.Delete delete -> applyDelete(delete);
        }
    }

    public void applyRemote(Operation op) {
        if (canApply(op)) {
            apply(op);
            applyPending();
        }
        else {
            pending.add(op);
        }
    }

    private void applyInsert(Operation.Insert op) {
        if (contains(op.id()))
            return;

        int parentIndex = indexOf(op.after());
        int position = parentIndex + 1;

        while (position < nodes.size()) {
            Node node = nodes.get(position);
            if (node.id.compareTo(op.id()) <= 0)
                break;
            position++;
        }

        Node newNode = new Node(op.id(), op.value());
        nodes.add(position, newNode);

        clock = Math.max(clock, op.id().counter());
    }

    private void applyDelete(Operation.Delete op) {
        Node toDelete = nodes.get(indexOf(op.target()));
        toDelete.deleted = true;
    }

    public Operation.Insert insertLocal(int index, char value) {
        CharId parent;
        if (index == 0)
            parent = CharId.ROOT;
        else
            parent = nodes.get(listIndexOfVisible(index-1)).id;

        CharId newCharId = new CharId(++clock, siteId);
        Operation.Insert op = new Operation.Insert(newCharId, parent, value);

        applyInsert(op);

        return op;
    }

    public Operation.Delete deleteLocal(int index) {
        Node node = nodes.get(listIndexOfVisible(index));
        Operation.Delete op = new Operation.Delete(node.id);

        applyDelete(op);

        return op;
    }

    int pendingCount() {
        return pending.size();
    }

    private boolean canApply(Operation op) {
        return switch (op) {
            case Operation.Insert insert -> contains(insert.after());
            case Operation.Delete delete -> contains(delete.target());
        };
    }

    private void applyPending() {
        boolean applied;
        do {
            applied = false;
            Iterator<Operation> it = pending.iterator();
            while (it.hasNext()) {
                Operation op = it.next();
                if (canApply(op)) {
                    it.remove();
                    apply(op);
                    applied = true;
                }
            }
        } while (applied);
    }

    private int indexOf(CharId id) {
        int index = findIndex(id);
        if (index >= 0)
            return index;
        else
            throw new IllegalArgumentException("No such id " + id);
    }

    private boolean contains(CharId id) {
        return findIndex(id) >= 0;
    }

    private int findIndex(CharId id) {
        for (int i = 0; i < nodes.size(); i++) {
            if (nodes.get(i).id.equals(id))
                return i;
        }
        return -1;
    }

    private int listIndexOfVisible(int visibleIndex) {
        int currentIndex = 0;
        for (int i = 1; i < nodes.size(); i++) {
            Node node = nodes.get(i);
            if (node.deleted)
                continue;

            if (currentIndex == visibleIndex)
                return i;

            currentIndex++;
        }
        throw new IndexOutOfBoundsException("No such index " + visibleIndex);
    }

    public String getText() {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i < nodes.size(); i++) {
            Node node = nodes.get(i);
            if (!node.deleted)
                sb.append(node.value);
        }
        return sb.toString();
    }
}
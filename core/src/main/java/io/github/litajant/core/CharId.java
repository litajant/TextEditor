package io.github.litajant.core;

public record CharId(long counter, String siteId) implements Comparable<CharId> {

    public static final CharId ROOT = new CharId(0, "");

    @Override
    public int compareTo(CharId other) {
        int compare = Long.compare(counter, other.counter);
        if (compare != 0)
            return compare;
        return this.siteId.compareTo(other.siteId);
    }
}
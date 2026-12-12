package io.github.litajant.core;

public sealed interface Operation {

    record Insert(CharId id, CharId after, char value) implements Operation {}

    record Delete(CharId target) implements Operation {}
}
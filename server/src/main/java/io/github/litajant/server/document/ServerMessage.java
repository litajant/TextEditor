package io.github.litajant.server.document;

import io.github.litajant.core.Operation;

import java.util.List;

public sealed interface ServerMessage {

    record Init(String siteId, List<Operation> operations) implements ServerMessage {}

    record RemoteOperation(Operation operation) implements ServerMessage {}
}
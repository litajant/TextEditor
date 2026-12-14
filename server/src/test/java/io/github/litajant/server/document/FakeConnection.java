package io.github.litajant.server.document;

import io.github.litajant.core.Operation;
import io.github.litajant.core.RgaDocument;

import java.util.ArrayList;
import java.util.List;

/** Udaje połączenie klienta: zapisuje otrzymane wiadomości i prowadzi własną kopię dokumentu. */
class FakeConnection implements ClientConnection {

    private final String siteId;
    final List<ServerMessage> received = new ArrayList<>();
    final RgaDocument document;

    FakeConnection(String siteId) {
        this.siteId = siteId;
        this.document = new RgaDocument(siteId);
    }

    @Override
    public String siteId() {
        return siteId;
    }

    @Override
    public void send(ServerMessage message) {
        received.add(message);
        // Zachowuje się jak prawdziwy klient: aplikuje to, co dostał.
        switch (message) {
            case ServerMessage.Init init -> init.operations().forEach(document::applyRemote);
            case ServerMessage.RemoteOperation remote -> document.applyRemote(remote.operation());
        }
    }

    List<Operation> receivedOperations() {
        return received.stream()
                .filter(m -> m instanceof ServerMessage.RemoteOperation)
                .map(m -> ((ServerMessage.RemoteOperation) m).operation())
                .toList();
    }
}
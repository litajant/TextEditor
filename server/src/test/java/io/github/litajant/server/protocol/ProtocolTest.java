package io.github.litajant.server.protocol;

import io.github.litajant.core.CharId;
import io.github.litajant.core.Operation;
import io.github.litajant.server.document.ServerMessage;
import org.junit.jupiter.api.Test;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProtocolTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    private static final Operation.Insert INSERT =
            new Operation.Insert(new CharId(1, "ola"), CharId.ROOT, 'H');
    private static final Operation.Delete DELETE =
            new Operation.Delete(new CharId(1, "ola"));

    @Test
    void operationsSurviveRoundTripThroughJson() {
        for (Operation op : List.of(INSERT, DELETE)) {
            String json = mapper.writeValueAsString(OperationDto.from(op));
            OperationDto back = mapper.readValue(json, OperationDto.class);
            assertEquals(op, back.toDomain(), "JSON: " + json);
        }
    }

    @Test
    void parsesInsertMessageSentByBrowser() {
        String json = """
                {"type": "op", "op": {"kind": "insert",
                  "id": {"counter": 1, "siteId": "ola"},
                  "after": {"counter": 0, "siteId": ""},
                  "value": "H"}}
                """;

        ClientMessage message = mapper.readValue(json, ClientMessage.class);

        var op = assertInstanceOf(ClientMessage.Op.class, message);
        assertEquals(INSERT, op.op().toDomain());
    }

    @Test
    void parsesDeleteMessageSentByBrowser() {
        String json = """
                {"type": "op", "op": {"kind": "delete",
                  "target": {"counter": 1, "siteId": "ola"}}}
                """;

        ClientMessage message = mapper.readValue(json, ClientMessage.class);

        var op = assertInstanceOf(ClientMessage.Op.class, message);
        assertEquals(DELETE, op.op().toDomain());
    }

    @Test
    void initMessageHasExpectedJsonShape() {
        var message = ServerMessageDto.from(new ServerMessage.Init("jan", List.of(INSERT)));

        String json = mapper.writeValueAsString(message);

        String expected = """
                {"type": "init", "siteId": "jan", "operations": [
                  {"kind": "insert", "id": {"counter": 1, "siteId": "ola"},
                   "after": {"counter": 0, "siteId": ""}, "value": "H"}]}
                """;
        assertEquals(mapper.readTree(expected), mapper.readTree(json));
    }

    @Test
    void remoteOperationMessageHasExpectedJsonShape() {
        var message = ServerMessageDto.from(new ServerMessage.RemoteOperation(DELETE));

        String json = mapper.writeValueAsString(message);

        String expected = """
                {"type": "op", "op": {"kind": "delete",
                  "target": {"counter": 1, "siteId": "ola"}}}
                """;
        assertEquals(mapper.readTree(expected), mapper.readTree(json));
    }

    @Test
    void unknownMessageTypeIsRejected() {
        String json = """
                {"type": "hack", "op": null}
                """;

        assertThrows(JacksonException.class, () -> mapper.readValue(json, ClientMessage.class));
    }
}
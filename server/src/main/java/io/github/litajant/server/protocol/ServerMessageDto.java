package io.github.litajant.server.protocol;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.github.litajant.server.document.ServerMessage;

import java.util.List;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = ServerMessageDto.Init.class, name = "init"),
        @JsonSubTypes.Type(value = ServerMessageDto.Op.class, name = "op")
})
public sealed interface ServerMessageDto {

    record Init(String siteId, List<OperationDto> operations) implements ServerMessageDto {}

    record Op(OperationDto op) implements ServerMessageDto {}

    static ServerMessageDto from(ServerMessage message) {
        return switch (message) {
            case ServerMessage.Init init -> new Init(
                    init.siteId(),
                    init.operations().stream().map(OperationDto::from).toList());
            case ServerMessage.RemoteOperation remote -> new Op(OperationDto.from(remote.operation()));
        };
    }
}
package io.github.litajant.server.protocol;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = ClientMessage.Op.class, name = "op")
})
public sealed interface ClientMessage {

    record Op(OperationDto op) implements ClientMessage {}
}
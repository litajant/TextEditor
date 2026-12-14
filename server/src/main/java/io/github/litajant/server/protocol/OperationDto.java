package io.github.litajant.server.protocol;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.github.litajant.core.CharId;
import io.github.litajant.core.Operation;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "kind")
@JsonSubTypes({
        @JsonSubTypes.Type(value = OperationDto.Insert.class, name = "insert"),
        @JsonSubTypes.Type(value = OperationDto.Delete.class, name = "delete")
})
public sealed interface OperationDto {

    record Insert(CharId id, CharId after, char value) implements OperationDto {
        @Override
        public Operation toDomain() {
            return new Operation.Insert(id, after, value);
        }
    }

    record Delete(CharId target) implements OperationDto {
        @Override
        public Operation toDomain() {
            return new Operation.Delete(target);
        }
    }

    Operation toDomain();

    static OperationDto from(Operation op) {
        return switch (op) {
            case Operation.Insert insert -> new Insert(insert.id(), insert.after(), insert.value());
            case Operation.Delete delete -> new Delete(delete.target());
        };
    }
}
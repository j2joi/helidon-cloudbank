package helidon.cloudbank.dto;

import jakarta.json.bind.annotation.JsonbCreator;

public record MessageDto(
                String system,
                String agent,
                String you) {

        // @JsonbCreator
        // public MessageDto {
        // }

}

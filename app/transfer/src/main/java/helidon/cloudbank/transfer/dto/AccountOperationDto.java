package helidon.cloudbank.transfer.dto;

import java.math.BigDecimal;

public record AccountOperationDto(long accountId, BigDecimal amount) {

}

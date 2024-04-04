package helidon.cloudbank.transfer.dto;

import java.math.BigDecimal;

public record AccountOperation(long account, BigDecimal amount) {

}

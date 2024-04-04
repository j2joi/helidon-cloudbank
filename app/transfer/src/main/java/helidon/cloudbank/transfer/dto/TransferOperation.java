package helidon.cloudbank.transfer.dto;

import java.math.BigDecimal;

public record TransferOperation(BigDecimal amount, long from, long to) {

}

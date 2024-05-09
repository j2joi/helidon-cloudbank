package helidon.cloudbank.transfer.dto;

import java.math.BigDecimal;

public record TransferOperationDto(long customerId, long fromAccountId, long toAccountId, BigDecimal amount) {

}

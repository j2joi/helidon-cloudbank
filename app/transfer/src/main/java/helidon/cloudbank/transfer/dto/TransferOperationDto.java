package helidon.cloudbank.transfer.dto;

import java.math.BigDecimal;

public record TransferOperationDto(BigDecimal amount, long fromAccountId, long toAccountId) {

}

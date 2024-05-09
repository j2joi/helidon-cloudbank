package helidon.cloudbank.bankfacade.dto;

import java.math.BigDecimal;

public record TransferOperationDto(long customerId, long fromAccountId, long toAccountId, BigDecimal amount) {

}

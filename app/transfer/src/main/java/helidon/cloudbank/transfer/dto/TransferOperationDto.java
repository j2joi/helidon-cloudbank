package helidon.cloudbank.transfer.dto;

import java.math.BigDecimal;
import java.util.Date;

// public record TransferOperationDto(long customerId, long fromAccountId, long toAccountId, BigDecimal amount) {}
public record TransferOperationDto(long customerId, long fromAccountId, long toAccountId, BigDecimal amount, Date transferDate, String memo){}

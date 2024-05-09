package helidon.cloudbank.dto;

import java.math.BigDecimal;

public record JournalDto(
        long accountId,
        BigDecimal journalAmount,
        long journalId,
        String journalType,
        String lraId,
        String lraState
) {}




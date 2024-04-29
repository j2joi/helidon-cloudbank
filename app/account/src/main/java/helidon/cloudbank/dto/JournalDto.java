package helidon.cloudbank.dto;

import java.math.BigDecimal;
import java.util.Objects;

public record JournalDto(
        long accountId,
        BigDecimal journalAmount,
        long journalId,
        String journalType,
        String lraId,
        String lraState
) {}




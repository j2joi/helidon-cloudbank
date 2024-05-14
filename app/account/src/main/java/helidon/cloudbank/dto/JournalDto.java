package helidon.cloudbank.dto;

import java.math.BigDecimal;

import jakarta.json.bind.annotation.JsonbCreator;

public record JournalDto(
                long accountId,
                BigDecimal journalAmount,
                long journalId,
                String journalType,
                String lraId,
                String lraState) {
        public JournalDto(long accountId, String journalType, String lraId, String lraState) {
                this(accountId, BigDecimal.ZERO, 0L, journalType, lraId, lraState);
        }

        public JournalDto(String journalType, String lraId, String lraState) {
                this(0L, BigDecimal.ZERO, 0L, journalType, lraId, lraState);
        }

        public JournalDto(long accountId, BigDecimal journalAmount,String journalType, String lraId, String lraState) {
                this(accountId, journalAmount, 0L, journalType, lraId, lraState);
        }

        public JournalDto withLraState(String state) {
                return new JournalDto(accountId, journalAmount, journalId, journalType, lraId, state);
        }

        @JsonbCreator
        public JournalDto {}

}

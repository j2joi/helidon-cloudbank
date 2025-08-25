// Copyright (c) 2024 Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl.

package helidon.cloudbank.dto;

import jakarta.json.bind.annotation.JsonbCreator;

import java.math.BigDecimal;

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

        public JournalDto(long accountId, BigDecimal journalAmount, String journalType, String lraId, String lraState) {
                this(accountId, journalAmount, 0L, journalType, lraId, lraState);
        }

        public JournalDto withLraState(String state) {
                return new JournalDto(accountId, journalAmount, journalId, journalType, lraId, state);
        }

        @JsonbCreator
        public JournalDto {
        }

}

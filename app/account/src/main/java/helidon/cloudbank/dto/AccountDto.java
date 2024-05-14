// Copyright (c) 2024 Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl.

package helidon.cloudbank.dto;

import jakarta.json.bind.annotation.JsonbCreator;

import java.math.BigDecimal;
import java.util.Date;

public record AccountDto(
                BigDecimal accountBalance,
                long accountId,
                long accountCustomerId,
                String accountName,
                Date accountOpenedDate,
                String accountOtherDetails,
                String accountType) {

        public AccountDto(BigDecimal accountBalance, long accountCustomerId, String accountName,
                        String accountOtherDetails, String accountType) {
                this(accountBalance, 0, accountCustomerId, accountName, new Date(), accountOtherDetails, accountType);
        }

        public AccountDto(long accountId, long accountCustomerId, String accountName, String accountType) {
                this(BigDecimal.ZERO, accountId, accountCustomerId, accountName, new Date(), "Personal Account",
                                accountType);
        }

        public AccountDto withBalance(BigDecimal balance) {
                return new AccountDto(balance, accountId, accountCustomerId, accountName, accountOpenedDate,
                                accountOtherDetails, accountType);
        }

        @JsonbCreator
        public AccountDto {
        }
}

// Copyright (c) 2024 Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl.

package helidon.cloudbank.dto;

import jakarta.json.bind.annotation.JsonbCreator;

import java.math.BigDecimal;

public record AccountOperationDto(BigDecimal amount, long accountId, String lraId) {

    public AccountOperationDto(BigDecimal amount, long accountId) {
        this(amount, accountId, "unknown");
    }

    public AccountOperationDto(String lraId) {
        this(BigDecimal.ZERO, 0L, lraId);
    }

    @JsonbCreator
    public AccountOperationDto {
    }
}
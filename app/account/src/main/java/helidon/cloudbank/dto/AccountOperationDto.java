package helidon.cloudbank.dto;

import java.math.BigDecimal;

import jakarta.json.bind.annotation.JsonbCreator;

public record AccountOperationDto(BigDecimal amount, long accountId, String lraId) {
    
    public AccountOperationDto(BigDecimal amount, long accountId){
        this(amount, accountId,"unknown");
    }

    public AccountOperationDto(String lraId){
        this(BigDecimal.ZERO, 0L,lraId);
    }
    @JsonbCreator
    public AccountOperationDto {}
}
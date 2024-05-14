package helidon.cloudbank.dto;

import java.math.BigDecimal;
import java.util.Date;

import jakarta.json.bind.annotation.JsonbCreator;


public record AccountDto(
        BigDecimal accountBalance,
        long accountId,
        long accountCustomerId,
        String accountName,
        Date accountOpenedDate,
        String accountOtherDetails,
        String accountType) {
        
        
        public AccountDto(BigDecimal accountBalance, long accountCustomerId,String accountName,String accountOtherDetails, String accountType) {
                this(accountBalance,0,accountCustomerId,accountName,new Date(),accountOtherDetails,accountType);
        }
        public AccountDto(long accountId, long accountCustomerId,String accountName, String accountType) {
                this(BigDecimal.ZERO,accountId,accountCustomerId,accountName,new Date(),"Personal Account",accountType);
        }
        public AccountDto withBalance(BigDecimal balance) {
                return new AccountDto(balance,accountId,accountCustomerId,accountName,accountOpenedDate,accountOtherDetails,accountType);
        }
        @JsonbCreator
        public AccountDto {}
}


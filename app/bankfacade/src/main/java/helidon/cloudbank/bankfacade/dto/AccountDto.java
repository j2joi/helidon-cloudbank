package helidon.cloudbank.bankfacade.dto;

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

}


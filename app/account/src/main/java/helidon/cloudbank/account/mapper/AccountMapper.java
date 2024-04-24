package helidon.cloudbank.account.mapper;

import helidon.cloudbank.account.model.Account;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;
import helidon.cloudbank.dto.AccountDto;

import java.util.List;

@Mapper
public interface AccountMapper {

    AccountMapper INSTANCE = Mappers.getMapper(AccountMapper.class);

    @Mapping(source = "accountBalance", target = "accountBalance")
    @Mapping(source = "accountId", target = "accountId")
    @Mapping(source = "accountCustomerId", target = "accountCustomerId")
    @Mapping(source = "accountName", target = "accountName")
    @Mapping(source = "accountOpenedDate", target = "accountOpenedDate")
    @Mapping(source = "accountOtherDetails", target = "accountOtherDetails")
    @Mapping(source = "accountType", target = "accountType")

    AccountDto toAccountDto(Account account);

    @Mapping(source = "accountBalance", target = "accountBalance")
    @Mapping(source = "accountId", target = "accountId")
    @Mapping(source = "accountCustomerId", target = "accountCustomerId")
    @Mapping(source = "accountName", target = "accountName")
    @Mapping(source = "accountOpenedDate", target = "accountOpenedDate")
    @Mapping(source = "accountOtherDetails", target = "accountOtherDetails")
    @Mapping(source = "accountType", target = "accountType")
    Account toAccount(AccountDto acctDto);

    List<AccountDto> toAccountDtos(List<Account> accounts);
}

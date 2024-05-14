package helidon.cloudbank.account.mapper;

import helidon.cloudbank.account.model.Account;
import org.mapstruct.*;
import org.mapstruct.factory.Mappers;
import helidon.cloudbank.dto.AccountDto;

import java.util.List;

@Mapper(
        componentModel = MappingConstants.ComponentModel.CDI,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface AccountMapper {

    AccountMapper INSTANCE = Mappers.getMapper(AccountMapper.class);

    @Mappings({
            @Mapping(source = "accountBalance", target = "accountBalance"),
            @Mapping(source = "accountId", target = "accountId"),
            @Mapping(source = "accountCustomerId", target = "accountCustomerId"),
            @Mapping(source = "accountName", target = "accountName"),
            @Mapping(source = "accountOpenedDate", target = "accountOpenedDate"),
            @Mapping(source = "accountOtherDetails", target = "accountOtherDetails"),
            @Mapping(source = "accountType", target = "accountType"),
            @Mapping(target = "withBalance", ignore=true)
    })
    AccountDto toAccountDto(Account account);

    @InheritInverseConfiguration
    Account toAccount(AccountDto acctDto);

    List<AccountDto> toAccountDtos(List<Account> accounts);
}

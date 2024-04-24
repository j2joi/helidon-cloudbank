package helidon.cloudbank.account.svc;

import java.util.List;
import java.util.Optional;

import helidon.cloudbank.account.mapper.AccountMapper;
import helidon.cloudbank.account.model.Account;
import helidon.cloudbank.dto.AccountDto;
import helidon.cloudbank.dto.JournalDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;

import java.util.logging.Logger;

@ApplicationScoped
public class AccountService {

    private static final Logger logger = Logger.getLogger(AccountService.class.getName());
    @PersistenceContext(unitName = "account")
    private EntityManager entityManager;

    @Inject
    public AccountService() {

    }

    public AccountDto saveAndFlush(AccountDto acctDto) {

        entityManager.persist(AccountMapper.INSTANCE.toAccount(acctDto));
        entityManager.flush();
        return acctDto;

    }

    public Optional<AccountDto> getAccountForJournal(JournalDto journal) throws Exception {
        Optional<AccountDto> account = findAccountById(journal.getAccountId());
        if (account.isEmpty()) {
            throw new Exception("Invalid accountName:" + journal.getAccountId());
        }
        return Optional.of(account.get());
    }

    public Optional<AccountDto> getAccountForAccountId(long accountId) {
        Optional<AccountDto> account = findAccountById(accountId);
        if (account.isEmpty()) {
            return null;
        }
        return Optional.of(account.get());
    }

    public void saveAccount(AccountDto account) {
        logger.info(String.format("saveAccount: %s, balance: %s", account.getAccountId(),account.getAccountBalance()));
        save(account);
    }



    public List<AccountDto> findAll() {
        TypedQuery<Account> query = entityManager.createNamedQuery("getAccounts", Account.class);
        List<AccountDto> accounts = AccountMapper.INSTANCE.toAccountDtos(query.getResultList());
        return accounts;

    }

    public Optional<AccountDto> findAccountById(long accountId) {
        TypedQuery<Account> query = entityManager.createNamedQuery("findAcctById", Account.class);
        Account acct = query.setParameter("accountId", accountId).getSingleResult();
        AccountDto response = AccountMapper.INSTANCE.toAccountDto(acct);
        return Optional.ofNullable(response);
    }

    public List<AccountDto> findByAccountCustomerId(String customerId) {
        TypedQuery<Account> query = entityManager.createNamedQuery("findAcctByCustomerId", Account.class);
        List<Account> acct = query.setParameter("accountCustomerId", customerId).getResultList();
        List<AccountDto> accts = AccountMapper.INSTANCE.toAccountDtos(acct);
        return accts;

    }

    public int deleteById(long accountId) {
        Query query = entityManager.createNamedQuery("deleteById");
        return query.executeUpdate();
    }


    @Transactional(Transactional.TxType.REQUIRED)
    public void save(AccountDto account) {
        entityManager.merge(AccountMapper.INSTANCE.toAccount(account));
        // return null;//TO DO
    }
}

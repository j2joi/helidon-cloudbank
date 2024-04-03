package helidon.cloudbank.account;

import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class AccountService {

    private final AccountRepository repository;

    @Inject
    public AccountService(AccountRepository repository) {
        this.repository = repository;
    }

    public Account saveAndFlush(Account account) {
        return repository.saveAndFlush(account);
    }

    public void save(Account account) {
        repository.save(account);
    }

    public List<Account> findAll() {
        return repository.getAllAccounts();
    }

    public Optional<Account> findByAccountId(long accountId) {
        return repository.findAccountById(accountId);
    }

    public List<Account> findByAccountCustomerId(String customerId) {
        return repository.findByAccountCustomerId(customerId);
    }

    public long deleteById(long accountId) {
        return repository.deleteById(accountId);
    }
}

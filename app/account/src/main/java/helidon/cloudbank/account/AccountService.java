package helidon.cloudbank.account;


import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.List;
import java.util.Optional;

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
    // public Account save(Account account) {
        // return saveAndFlush(account);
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

    public int deleteById(long accountId) {
        return repository.deleteById(accountId);
    }
}

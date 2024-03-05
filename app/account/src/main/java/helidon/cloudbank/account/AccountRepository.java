package helidon.cloudbank.account;

import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.*;
import jakarta.transaction.Transactional;
@ApplicationScoped
public class AccountRepository {

    @PersistenceContext(unitName = "account")
    private EntityManager entityManager;

    @Inject
    public AccountRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
        entityManager.setFlushMode(FlushModeType.AUTO);
    }

    public Account saveAndFlush(Account account) {
        entityManager.persist(account);
        return null;//TO DO
    }

    public List<Account> getAllAccounts() {
        TypedQuery<Account> query = entityManager.createNamedQuery("getAccounts", Account.class);
        return query.getResultList();
    }

    public Optional<Account> findAccountById(long accountId) {
        TypedQuery<Account> query = entityManager.createNamedQuery("findAcctById", Account.class);
        return Optional.ofNullable(query.setParameter("accountId", accountId).getSingleResult());
    }

    public List<Account> findByAccountCustomerId(String customerId) {
        TypedQuery<Account> query = entityManager.createNamedQuery("findAcctByCustomerId", Account.class);
        return query.setParameter("customerId", customerId).getResultList();
    }

    public int deleteById(long accountId) {
        Query query = entityManager.createNamedQuery("deleteById");
        return query.executeUpdate();
    }


}


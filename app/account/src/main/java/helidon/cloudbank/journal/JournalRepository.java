package helidon.cloudbank.journal;

import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class JournalRepository {

    @PersistenceContext(unitName = "journal")
    private EntityManager entityManager;

    @Transactional(Transactional.TxType.REQUIRED)
    public Journal saveAndFlush(Journal journal) {
        entityManager.persist(journal);
        return null;//TO DO
    }

    public List<Journal> findJournalByAccountId(long accountId) {
        TypedQuery<Journal> query = entityManager.createNamedQuery("findAcctById", Journal.class);
        return query.setParameter("accountId", accountId).getResultList();
    }

    public Optional<Journal> findJournalById(long journalId) {
        TypedQuery<Journal> query = entityManager.createNamedQuery("findJournalById", Journal.class);
        return Optional.ofNullable(query.setParameter("journalId", journalId).getSingleResult());
    }

    public Journal findJournalByLraIdAndJournalType(String lraId, String journalType) {
        TypedQuery<Journal> query = entityManager.createNamedQuery("findJournalByLraIdAndJournalType", Journal.class);
        query.setParameter("lraId", lraId);
        query.setParameter("journalType", journalType);
        return query.getSingleResult();
    }

    public void save(Journal journal) {
        entityManager.merge(journal);
    }
}

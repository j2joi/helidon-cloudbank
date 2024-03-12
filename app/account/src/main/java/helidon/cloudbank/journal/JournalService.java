package helidon.cloudbank.journal;

import helidon.cloudbank.account.Account;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Optional;


@ApplicationScoped
public class JournalService {

    private final JournalRepository repository;

    @Inject
    public JournalService(JournalRepository repository) {
        this.repository = repository;
    }

    public List<Journal> findByAccountId(long accountId) {
        return repository.findJournalByAccountId(accountId);
    }
    @Transactional(Transactional.TxType.REQUIRED)
    public Journal saveAndFlush(Journal journal) {
        return repository.saveAndFlush(journal);
    }
    @Transactional(Transactional.TxType.REQUIRED)
    public void save(Journal journal) { 
        repository.save(journal);
    }

    public List<Journal> findJournalByAccountId(long accountId) {
        return repository.findJournalByAccountId(accountId);
    }

    public Optional<Journal> findById(long journalId) {
        return repository.findJournalById(journalId);
    }

    public Journal findJournalByLraIdAndJournalType(String lraId, String journalType) {
        return repository.findJournalByLraIdAndJournalType(lraId, journalType);
    }
    



}

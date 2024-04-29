package helidon.cloudbank.account.svc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import helidon.cloudbank.account.mapper.JournalMapper;
import helidon.cloudbank.dto.JournalDto;
import helidon.cloudbank.account.model.Journal;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.lra.annotation.ParticipantStatus;

@ApplicationScoped
public class JournalService {

    @PersistenceContext(unitName = "journal")
    private EntityManager entityManager;

    @Inject
    public JournalService() {

    }

    @Transactional(Transactional.TxType.REQUIRED)
    public void save(JournalDto journalDto) {
        entityManager.persist(
                JournalMapper.INSTANCE.dtoToJournal(journalDto));
    }


    public JournalDto getJournalForLRAid(String lraId, String journalType) throws Exception {
        JournalDto journal = findJournalByLraIdAndJournalType(lraId, journalType);
        if (journal == null) {
            save(new Journal("unknown", -1, BigDecimal.ZERO, lraId,
                    getStatusString(ParticipantStatus.FailedToComplete)));
            throw new Exception("Journal entry does not exist for lraId:" + lraId);
        }
        return journal;
    }

    public ParticipantStatus status(String lraId, String journalType) throws Exception {
        JournalDto journal = getJournalForLRAid(lraId, journalType);
        if (getStatusFromString(journal.lraState()).equals(ParticipantStatus.Compensated)) {
            return ParticipantStatus.Compensated;
        } else {
            return ParticipantStatus.Completed;
        }
    }

    /**
     * Update the LRA status in the journal table during the "after LRA" phase.
     *
     * @param lraId LRA Id
     * @param status Status
     * @param journalType Journal Type
     * @throws Exception Exception
     */
    public void afterLRA(String lraId, String status, String journalType) throws Exception {
        JournalDto journal = getJournalForLRAid(lraId, journalType);
        Journal jrnl = JournalMapper.INSTANCE.dtoToJournal(journal);
        jrnl.setLraState(status);
        save(JournalMapper.INSTANCE.journalToJournalDto(jrnl));
    }

    /**
     * Get status od LRA participant.
     *
     * @param status Status code
     * @return Returns status code
     */
    public static String getStatusString(ParticipantStatus status) {
        return switch (status) {
            case Compensated ->
                    "Compensated";
            case Completed ->
                    "Completed";
            case FailedToCompensate ->
                    "Failed to Compensate";
            case FailedToComplete ->
                    "Failed to Complete";
            case Active ->
                    "Active";
            case Compensating ->
                    "Compensating";
            case Completing ->
                    "Completing";
            default ->
                    "Unknown";
        };
    }

    /**
     * Get LRA Status from a string.
     *
     * @param statusString Status
     * @return Participant Status
     */
    public static ParticipantStatus getStatusFromString(String statusString) {
        return switch (statusString) {
            case "Compensated" ->
                    ParticipantStatus.Compensated;
            case "Completed" ->
                    ParticipantStatus.Completed;
            case "Failed to Compensate" ->
                    ParticipantStatus.FailedToCompensate;
            case "Failed to Complete" ->
                    ParticipantStatus.FailedToComplete;
            case "Active" ->
                    ParticipantStatus.Active;
            case "Compensating" ->
                    ParticipantStatus.Compensating;
            case "Completing" ->
                    ParticipantStatus.Completing;
            default ->
                    null;
        };
    }



    @Transactional(Transactional.TxType.REQUIRED)
    public JournalDto saveAndFlush(JournalDto journalDto) {
        entityManager.persist(JournalMapper.INSTANCE.dtoToJournal(journalDto));
        return journalDto;
    }

    public List<JournalDto> findJournalByAccountId(long accountId) {
        TypedQuery<Journal> query = entityManager.createNamedQuery("findAcctById", Journal.class);
        List<Journal> journals =  query.setParameter("accountId", accountId).getResultList();
        return JournalMapper.INSTANCE.toJournalDtos(journals);
    }

    public Optional<JournalDto> findJournalById(long journalId) {
        TypedQuery<Journal> query = entityManager.createNamedQuery("findJournalById", Journal.class);
        Journal jrnl = query.setParameter("journalId", journalId).getSingleResult();
        JournalDto response = JournalMapper.INSTANCE.journalToJournalDto(jrnl);
        return Optional.ofNullable(response);
    }

    public JournalDto findJournalByLraIdAndJournalType(String lraId, String journalType) {
        TypedQuery<Journal> query = entityManager.createNamedQuery("findJournalByLraIdAndJournalType", Journal.class);
        query.setParameter("lraId", lraId);
        query.setParameter("journalType", journalType);
        return JournalMapper.INSTANCE.journalToJournalDto(query.getSingleResult());
    }

    public void save(Journal journal) {
        entityManager.merge(journal);
    }
}

package helidon.cloudbank.account;

import helidon.cloudbank.journal.Journal;
import helidon.cloudbank.journal.JournalService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;
import org.slf4j.LoggerFactory;
import org.slf4j.Logger;
import org.eclipse.microprofile.lra.annotation.ParticipantStatus;

import java.util.Optional;


@ApplicationScoped
public class AccountTransferDAO {
    // @Inject
    // private AccountTransferDAO singleton;
    // final AccountService accountSvc;
    // final JournalService journalSvc;
    // @Inject
    private final AccountService accountSvc;
    // @Inject
    private final JournalService journalSvc;

    Logger log = LoggerFactory.getLogger(helidon.cloudbank.account.AccountTransferDAO.class.getName());

    /**
     * Initialize account and journal repository.
     *
     * @param accountSvc Account Repository
     * @param journalSvc Journal Repository
     */
    @Inject
    public AccountTransferDAO(AccountService accountSvc, JournalService journalSvc) {
        this.accountSvc = accountSvc;
        this.journalSvc = journalSvc;
        // singleton = this;
        log.info("AccountTransferDAO accountSvc = " + accountSvc
                + ", journalSvc = " + journalSvc);
    }

    // public static AccountTransferDAO instance() {
    //     // if (singleton == null){
    //     //     LoggerFactory.getLogger(helidon.cloudbank.account.AccountTransferDAO.class.getName()).info("AccountTransfer DAO is null");;
    //     // }        
    //     return singleton;
    // }

    /**
     * Get status od LRA participant.
     *
     * @param status Status code
     * @return Returns status code
     */
    public static String getStatusString(ParticipantStatus status) {
        return switch (status) {
            case Compensated -> "Compensated";
            case Completed -> "Completed";
            case FailedToCompensate -> "Failed to Compensate";
            case FailedToComplete -> "Failed to Complete";
            case Active -> "Active";
            case Compensating -> "Compensating";
            case Completing -> "Completing";
            default -> "Unknown";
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
            case "Compensated" -> ParticipantStatus.Compensated;
            case "Completed" -> ParticipantStatus.Completed;
            case "Failed to Compensate" -> ParticipantStatus.FailedToCompensate;
            case "Failed to Complete" -> ParticipantStatus.FailedToComplete;
            case "Active" -> ParticipantStatus.Active;
            case "Compensating" -> ParticipantStatus.Compensating;
            case "Completing" -> ParticipantStatus.Completing;
            default -> null;
        };
    }

    public void saveAccount(Account account) {
        log.info("saveAccount account" + account.getAccountId() + " account" + account.getAccountBalance());
        accountSvc.save(account);
    }

    /**
     * TO-DO.
     *
     * @param lraId       LRA Id
     * @param journalType Journal Type
     * @return Participant Status
     * @throws Exception Exception
     */
    public Response status(String lraId, String journalType) throws Exception {
        Journal journal = getJournalForLRAid(lraId, journalType);
        if (AccountTransferDAO.getStatusFromString(journal.getLraState()).equals(ParticipantStatus.Compensated)) {
            return Response.ok(ParticipantStatus.Compensated,
                    Status.OK.getReasonPhrase())
                    .build();
        } else {
            return Response.ok(ParticipantStatus.Completed,
                    Status.OK.getReasonPhrase())
                    .build();
        }
    }

    /**
     * Update the LRA status in the journal table during the "after LRA" phase.
     *
     * @param lraId       LRA Id
     * @param status      Status
     * @param journalType Journal Type
     * @throws Exception Exception
     */
    public void afterLRA(String lraId, String status, String journalType) throws Exception {
        Journal journal = getJournalForLRAid(lraId, journalType);
        journal.setLraState(status);
        journalSvc.save(journal);
    }

    public Optional<Account> getAccountForJournal(Journal journal) throws Exception {
        Optional<Account> account = accountSvc.findByAccountId(journal.getAccountId());
        if (account.isEmpty()) {
            throw new Exception("Invalid accountName:" + journal.getAccountId());
        }
        return Optional.of(account.get());
    }

    public Optional<Account> getAccountForAccountId(long accountId) {
        Optional<Account> account = accountSvc.findByAccountId(accountId);
        if (account.isEmpty()) {
            return null;
        }
        return Optional.of(account.get());
    }

    public Journal getJournalForLRAid(String lraId, String journalType) throws Exception {
        Journal journal = journalSvc.findJournalByLraIdAndJournalType(lraId, journalType);
        if (journal == null) {
            journalSvc.save(new Journal("unknown", -1, 0, lraId,
                    AccountTransferDAO.getStatusString(ParticipantStatus.FailedToComplete)));
            throw new Exception("Journal entry does not exist for lraId:" + lraId);
        }
        return journal;
    }

    public void saveJournal(Journal journal) {
        journalSvc.save(journal);
    }
    
    public Journal saveAndFlushJournal(Journal journal) {
        return journalSvc.saveAndFlush(journal);
    }

}

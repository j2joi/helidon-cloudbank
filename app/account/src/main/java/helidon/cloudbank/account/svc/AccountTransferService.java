package helidon.cloudbank.account.svc;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.lang.System.Logger;
import java.math.BigDecimal;
import java.util.Optional;

import org.eclipse.microprofile.lra.annotation.ParticipantStatus;

import helidon.cloudbank.account.model.Journal;
import helidon.cloudbank.dto.AccountDto;
import helidon.cloudbank.dto.AccountOperationDto;
import helidon.cloudbank.dto.JournalDto;

@ApplicationScoped
public class AccountTransferService {

    public static final String DEPOSIT = "DEPOSIT";
    public static final String WITHDRAW = "WITHDRAW";
    private final AccountService accountSvc;

    private final JournalService journalSvc;

    private static final Logger logger = System.getLogger(AccountTransferService.class.getName());

    /**
     * Initialize account and journal repository.
     *
     * @param accountSvc Account Repository
     * @param journalSvc Journal Repository
     */
    @Inject
    public AccountTransferService(AccountService accountSvc, JournalService journalSvc) {
        this.accountSvc = accountSvc;
        this.journalSvc = journalSvc;
        logger.log(Logger.Level.INFO,
                String.format("AccountTransferDAO accountSvc: %s, journalSvc: %s", accountSvc, journalSvc));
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

    /**
     * TO-DO.
     *
     * @param account AccountDto
     * @return voids
     * @throws Exception Exception
     */
    public void saveAccount(AccountDto account) {
        logger.log(Logger.Level.INFO, String.format("saveAccount: and balance: %s from Dto: ", account));
        accountSvc.saveAccount(account);
    }

    /**
     * TO-DO.
     *
     * @param lraId       LRA Id
     * @param journalType Journal Type
     * @return Participant Status
     * @throws Exception Exception
     */
    public ParticipantStatus status(String lraId, String journalType) throws Exception {
        JournalDto journal = getJournalForLRAid(lraId, journalType);
        if (AccountTransferService.getStatusFromString(journal.lraState()).equals(ParticipantStatus.Compensated)) {
            return ParticipantStatus.Compensated;
        } else {
            return ParticipantStatus.Completed;
        }
    }

    /**
     * Update the LRA status in the journal table during the "after LRA" phase.
     *
     * @param journalDto JournalDto
     * @throws Exception Exception
     */
    public void afterLRA(JournalDto journalTx) throws Exception {
        JournalDto journal = getJournalForLRAid(journalTx.lraId(), journalTx.journalType());
        journal = journal.withLraState(journalTx.lraState());
        journalSvc.save(journal);
    }

    public Optional<AccountDto> getAccountForJournal(JournalDto journal) throws Exception {
        Optional<AccountDto> account = accountSvc.findAccountById(journal);
        if (account.isEmpty()) {
            throw new Exception("Invalid accountName:" + journal.accountId());
        }
        return Optional.of(account.get());
    }

    public Optional<AccountDto> getAccountForAccountId(long accountId) {
        Optional<AccountDto> account = accountSvc.findAccountById(accountId);
        if (account.isEmpty()) {
            return null;
        }
        return Optional.of(account.get());
    }

    public JournalDto getJournalForLRAid(String lraId, String journalType) throws Exception {
        Optional<JournalDto> journal = journalSvc.findJournalByLraIdAndJournalType(lraId, journalType);
        if (!journal.isPresent()) {
            Journal journalFTC = new Journal();
            journalFTC.setJournalType("unknown");
            journalFTC.setAccountId(-1);
            journalFTC.setJournalAmount(BigDecimal.ZERO);
            journalFTC.setLraId(lraId);
            journalFTC.setLraState(AccountTransferService.getStatusString(ParticipantStatus.FailedToComplete));
            journalSvc.save(journalFTC);
            throw new Exception("Journal entry does not exist for lraId:" + lraId);
        }
        return journal.get();
    }

    public void saveJournal(JournalDto journal) {
        journalSvc.save(journal);
    }

    public JournalDto saveAndFlushJournal(JournalDto journal) {
        return journalSvc.saveAndFlush(journal).orElseThrow(() -> new IllegalArgumentException("Invalid Journal"));
    }

    @Transactional(Transactional.TxType.REQUIRES_NEW)
    public void updateAccountandJournal(String lraId) throws Exception {
        JournalDto journal = getJournalForLRAid(lraId, AccountTransferService.DEPOSIT);

        Optional<AccountDto> account = accountSvc.getAccountForJournal(journal);
        if (account.isPresent()) {
            journal = journal.withLraState(AccountTransferService.getStatusString(ParticipantStatus.Completing));
            AccountDto dto = account.get().withBalance(account.get().accountBalance().add(journal.journalAmount()));
            accountSvc.saveAccount(dto);
            journal = journal.withLraState(AccountTransferService.getStatusString(ParticipantStatus.Completed));
            journalSvc.save(journal);
        }
    }

    @Transactional(Transactional.TxType.REQUIRES_NEW)
    public Optional<AccountOperationDto> withdraw(AccountOperationDto operation) {

        Optional<AccountDto> account = accountSvc.getAccountById(operation);
        account.orElseThrow(() -> {
            logDefaultJournal(operation, WITHDRAW, ParticipantStatus.Active);
            return new IllegalArgumentException("Incorrect Account");
        });
        // Check if the account have enough funds

        if (account.get().accountBalance().compareTo(operation.amount()) < 0) {
            logWithdrawRecord(operation, ParticipantStatus.Active);
            logger.log(Logger.Level.INFO, String.format("Insufficient funds in account %s.", operation));
            return Optional.empty();
        } else {
            // Account has funds. Set new balance.
            AccountDto acct = account.get().withBalance(account.get().accountBalance().subtract(operation.amount()));
            accountSvc.saveAccount(acct);
            logWithdrawRecord(operation, ParticipantStatus.Active);

            logger.log(Logger.Level.DEBUG, String.format("Account update with balance : %s", account));
            return Optional.of(operation);
        }
    }

    @Transactional(Transactional.TxType.REQUIRES_NEW)
    public void compensate(AccountOperationDto operation) {
        AccountDto account;
        JournalDto journal;
        // Find existing Journal by TransacctionID (lraId)
        Optional<JournalDto> journalResult = journalSvc.findJournalByLraIdAndJournalType(operation.lraId(),
                AccountTransferService.WITHDRAW);
        journal = journalResult.orElseThrow(() -> new IllegalArgumentException("Incorrect Operation ID and Type"));

        // Find Account in Journal record.
        Optional<AccountDto> accountResult = accountSvc.getAccountForJournal(journal);
        account = accountResult.orElseThrow(() -> new IllegalArgumentException("Can't compensate Invalid Account"));

        // Update Journal to Compensating
        journal = journal.withLraState(AccountTransferService.getStatusString(ParticipantStatus.Compensating));

        // Update Account Balance with new Balanace
        account = account.withBalance(account.accountBalance().add(journal.journalAmount()));

        // Store Account
        accountSvc.saveAccount(account);
        logger.log(Logger.Level.DEBUG, String.format("Compensate: Account updated with balance : %s", account));

        // Store Journal
        journal = journal.withLraState(AccountTransferService.getStatusString(ParticipantStatus.Compensated));
        journalSvc.save(journal);
        logger.log(Logger.Level.DEBUG, String.format("Compensate: Journal updated with balance : %s", account));
    }

    public void deposit(AccountOperationDto accountOperationDto) {
        Optional<AccountDto> accountResult = accountSvc.getAccountById(accountOperationDto);
        AccountDto account = accountResult
                .orElseThrow(() -> {
                    logDefaultJournal(accountOperationDto, DEPOSIT, ParticipantStatus.Active);
                    return new IllegalArgumentException("deposit failed: account does not exist");
                });
        logDespositJournal(accountOperationDto, ParticipantStatus.Active);
    }

    private void logDefaultJournal(AccountOperationDto dto, String operationType, ParticipantStatus status) {
        logToJournal(new JournalDto(dto.accountId(), BigDecimal.ZERO, operationType, dto.lraId(),
                AccountTransferService.getStatusString(status)));
    }

    private void logWithdrawRecord(AccountOperationDto dto, ParticipantStatus status) {
        logToJournal(new JournalDto(dto.accountId(), dto.amount(), 0L, AccountTransferService.WITHDRAW, dto.lraId(),
                AccountTransferService.getStatusString(status)));
    }

    private void logDespositJournal(AccountOperationDto dto, ParticipantStatus status) {
        logToJournal(new JournalDto(dto.accountId(), dto.amount(), 0L, AccountTransferService.DEPOSIT, dto.lraId(),
                AccountTransferService.getStatusString(status)));
    }

    private void logToJournal(JournalDto journal) {

        journalSvc.saveAndFlush(journal);

    }
}

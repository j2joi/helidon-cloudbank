package helidon.cloudbank.account.rest;

import java.math.BigDecimal;
import java.net.URI;
import java.util.Optional;
import java.lang.System.Logger;

import helidon.cloudbank.account.mapper.AccountMapper;
import helidon.cloudbank.account.mapper.JournalMapper;
import helidon.cloudbank.account.model.Account;
import helidon.cloudbank.dto.AccountDto;
import helidon.cloudbank.dto.JournalDto;
import org.eclipse.microprofile.lra.annotation.AfterLRA;
import org.eclipse.microprofile.lra.annotation.Compensate;
import org.eclipse.microprofile.lra.annotation.Complete;
import org.eclipse.microprofile.lra.annotation.ParticipantStatus;
import org.eclipse.microprofile.lra.annotation.Status;
import org.eclipse.microprofile.lra.annotation.ws.rs.LRA;
import static org.eclipse.microprofile.lra.annotation.ws.rs.LRA.LRA_HTTP_CONTEXT_HEADER;
import static org.eclipse.microprofile.lra.annotation.ws.rs.LRA.LRA_HTTP_ENDED_CONTEXT_HEADER;
import static org.eclipse.microprofile.lra.annotation.ws.rs.LRA.LRA_HTTP_PARENT_CONTEXT_HEADER;

import helidon.cloudbank.account.svc.AccountService;
import helidon.cloudbank.account.svc.JournalService;
import helidon.cloudbank.account.model.Journal;
import helidon.cloudbank.account.rest.WithdrawResource.AccountOperation;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@RequestScoped
@Path("/deposit")

public class DepositResource {

    private static final String DEPOSIT = "DEPOSIT";

    private final JournalService jrnlSvc;
    private final AccountService acctSvc;
    private static final Logger logger = System.getLogger(DepositResource.class.getName());

    @Inject
    public DepositResource(AccountService acctSvc, JournalService jrnlSvc) {

        this.acctSvc = acctSvc;
        this.jrnlSvc = jrnlSvc;
    }

    /**
     * Write journal entry re deposit amount. Do not increase actual bank
     * account amount
     */
    @POST
    @LRA(value = LRA.Type.MANDATORY, end = false)
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response deposit(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) Optional<URI> lraId, AccountOperation operation) {
        // JOI gross casting..
        long accountId = operation.account();
        long depositAmount = operation.amount();
        String slraId = "unknown";
        if (lraId.isPresent())
            slraId = lraId.get().toString();

        logger.log(Logger.Level.INFO,
                String.format("Action %s: depositing %s into account %s",
                        slraId, depositAmount, accountId));

        Optional<AccountDto> account = acctSvc.getAccountForAccountId(accountId);
        if (account.isEmpty()) {
            logger.log(Logger.Level.INFO,
                    String.format("Withdraw failed: Account %s does not exist.", accountId));
            jrnlSvc.saveAndFlush(
                    JournalMapper.INSTANCE.journalToJournalDto(
                            new Journal(
                                    DEPOSIT,
                                    accountId,
                                    BigDecimal.ZERO,
                                    slraId,
                                    JournalService.getStatusString(ParticipantStatus.Active))));
            return Response.ok("deposit failed: account does not exist").build();
        }
        jrnlSvc.saveAndFlush(
                JournalMapper.INSTANCE.journalToJournalDto(
                        new Journal(
                                DEPOSIT,
                                accountId,
                                BigDecimal.valueOf(depositAmount),
                                slraId,
                                JournalService.getStatusString(ParticipantStatus.Active))));
        logger.log(Logger.Level.INFO,
                String.format("Journal flushed: %s", slraId));
        return Response.ok("deposit succeeded").build();
    }

    /**
     * Increase balance amount as recorded in journal during deposit call.
     * Update LRA state to ParticipantStatus.Completed.
     */
    @PUT
    @Path("/complete")
    @Complete
    public Response completeWork(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) String lraId) throws Exception {
        logger.log(Logger.Level.INFO,
                String.format("Action %s: Deposit complete .", lraId));

        // get the journal and account...
        JournalDto journal = jrnlSvc.getJournalForLRAid(lraId, DEPOSIT);
        Optional<AccountDto> account = acctSvc.getAccountForJournal(journal);

        // set this LRA participant's status to completing...

        Journal jrnl = JournalMapper.INSTANCE.dtoToJournal(journal);
        jrnl.setLraState(JournalService.getStatusString(ParticipantStatus.Completing));

        // update the account balance and journal entry...
        Account acct = AccountMapper.INSTANCE.toAccount(account.get());
        acct.setAccountBalance(acct.getAccountBalance().add(jrnl.getJournalAmount()));

        acctSvc.saveAccount(AccountMapper.INSTANCE.toAccountDto(acct));
        jrnl.setLraState(JournalService.getStatusString(ParticipantStatus.Completed));

        jrnlSvc.save(JournalMapper.INSTANCE.journalToJournalDto(jrnl));

        // set this LRA participant's status to complete...
        return Response.ok(ParticipantStatus.Completed.name()).build();
    }

    /**
     * Update LRA state to ParticipantStatus.Compensated.
     */
    @PUT
    @Path("/compensate")
    @Compensate
    public Response compensateWork(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) String lraId)
            throws Exception {
        logger.log(Logger.Level.INFO,
                String.format("Action %s: Deposit compensate .", lraId));

        // Journal journal = AccountTransferDAO.instance().getJournalForLRAid(lraId,
        // DEPOSIT);
        JournalDto journal = jrnlSvc.getJournalForLRAid(lraId, DEPOSIT);
        Journal jrnl = JournalMapper.INSTANCE.dtoToJournal(journal);
        jrnl.setLraState(JournalService.getStatusString(ParticipantStatus.Compensated));

        jrnlSvc.save(JournalMapper.INSTANCE.journalToJournalDto(jrnl));
        return Response.ok(ParticipantStatus.Compensated.name()).build();
    }

    /**
     * Return status.
     */
    @GET
    @Path("/status")
    @Produces("text/plain")
    @Status
    public Response status(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) String lraId,
            @HeaderParam(LRA_HTTP_PARENT_CONTEXT_HEADER) String parentLRA) throws Exception {

        logger.log(Logger.Level.INFO,
                String.format("Action %s: Status check .", lraId));
        return Response.ok(
                jrnlSvc.status(lraId, DEPOSIT).name()).build();

    }

    /**
     * Delete journal entry for LRA.
     */
    @PUT
    @Path("/after")
    @Consumes("text/plain")
    @AfterLRA
    public Response afterLRA(@HeaderParam(LRA_HTTP_ENDED_CONTEXT_HEADER) String lraId,
            String status) throws Exception {
        logger.log(Logger.Level.INFO,
                String.format("After LRA Called: %s", lraId));
        jrnlSvc.afterLRA(lraId, status, DEPOSIT);
        return Response.ok("").build();
    }
}

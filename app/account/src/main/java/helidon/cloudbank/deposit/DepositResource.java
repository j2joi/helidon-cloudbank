package helidon.cloudbank.deposit;

import helidon.cloudbank.account.Account;
import helidon.cloudbank.account.AccountTransferDAO;
import helidon.cloudbank.journal.Journal;
import jakarta.enterprise.context.RequestScoped;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.eclipse.microprofile.lra.annotation.*;
import org.eclipse.microprofile.lra.annotation.ws.rs.LRA;

import java.util.Optional;

import static org.eclipse.microprofile.lra.annotation.ws.rs.LRA.*;


@RequestScoped
@Path("/deposit")

public class DepositResource {

    private static String DEPOSIT = "DEPOSIT";
    Logger log = LoggerFactory.getLogger(helidon.cloudbank.deposit.DepositResource.class.getName());

    /**
     * Write journal entry re deposit amount.
     * Do not increase actual bank account amount
     */
    @POST
    @LRA(value = LRA.Type.MANDATORY, end = false)
    public Response deposit(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) String lraId,
                            @QueryParam("accountId") long accountId,
                            @QueryParam("amount") long depositAmount) {
        log.info("...deposit " + depositAmount + " in account:" + accountId
                + " (lraId:" + lraId + ") finished (in pending state)");
        Optional<Account> account = AccountTransferDAO.instance().getAccountForAccountId(accountId);
        if (account.isEmpty()) {
            log.info("deposit failed: account does not exist");
            AccountTransferDAO.instance().saveJournal(
                    new Journal(
                            DEPOSIT,
                            accountId,
                            0,
                            lraId,
                            AccountTransferDAO.getStatusString(ParticipantStatus.Active)
                    )
            );
            return Response.ok("deposit failed: account does not exist").build();
        }
        AccountTransferDAO.instance().saveJournal(
                new Journal(
                        DEPOSIT,
                        accountId,
                        depositAmount,
                        lraId,
                        AccountTransferDAO.getStatusString(ParticipantStatus.Active)
                )
        );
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
        log.info("deposit complete called for LRA : " + lraId);

        // get the journal and account...
        Journal journal = AccountTransferDAO.instance().getJournalForLRAid(lraId, DEPOSIT);
        Optional<Account> account = AccountTransferDAO.instance().getAccountForJournal(journal);

        // set this LRA participant's status to completing...
        journal.setLraState(AccountTransferDAO.getStatusString(ParticipantStatus.Completing));

        // update the account balance and journal entry...
        account.get().setAccountBalance(account.get().getAccountBalance() + journal.getJournalAmount());
        AccountTransferDAO.instance().saveAccount(account.get());
        journal.setLraState(AccountTransferDAO.getStatusString(ParticipantStatus.Completed));
        AccountTransferDAO.instance().saveJournal(journal);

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
        log.info("deposit compensate called for LRA : " + lraId);

        Journal journal = AccountTransferDAO.instance().getJournalForLRAid(lraId, DEPOSIT);
        journal.setLraState(AccountTransferDAO.getStatusString(ParticipantStatus.Compensated));
        AccountTransferDAO.instance().saveJournal(journal);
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
        log.info("status called for LRA : " + lraId);

        return AccountTransferDAO.instance().status(lraId, DEPOSIT);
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
        log.info("After LRA Called : " + lraId);
        AccountTransferDAO.instance().afterLRA(lraId, status, DEPOSIT);
        return Response.ok("").build();
    }
}
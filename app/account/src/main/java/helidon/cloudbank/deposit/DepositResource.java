package helidon.cloudbank.deposit;

import helidon.cloudbank.account.Account;
import helidon.cloudbank.account.AccountTransferDAO;
import helidon.cloudbank.journal.Journal;
import helidon.cloudbank.withdraw.WithdrawResource.AccountOperation;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Response;
// import org.slf4j.Logger;
// import org.slf4j.LoggerFactory;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.eclipse.microprofile.lra.annotation.*;
import org.eclipse.microprofile.lra.annotation.ws.rs.LRA;

import java.net.URI;
import java.util.Optional;


import static org.eclipse.microprofile.lra.annotation.ws.rs.LRA.*;


@RequestScoped
@Path("/deposit")

public class DepositResource {

    private static String DEPOSIT = "DEPOSIT";
    
    private final AccountTransferDAO dao;
    // Logger log = LoggerFactory.getLogger(helidon.cloudbank.deposit.DepositResource.class.getName());
    private static final Logger log = Logger.getLogger(DepositResource.class.getName());     

    @Inject
    public DepositResource(AccountTransferDAO dao){
        this.dao =dao;
    }

    /**
     * Write journal entry re deposit amount.
     * Do not increase actual bank account amount
     */
    @POST
    @LRA(value = LRA.Type.MANDATORY, end = false)
    // public Response deposit(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) String lraId,
    //                         @QueryParam("accountId") long accountId,
    //                         @QueryParam("amount") long depositAmount) {
    public Response deposit(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) Optional<URI> lraId, AccountOperation operation) {    
        // JOI gross casting.. 
        long  accountId = operation.account();
        long depositAmount = operation.amount();
        log.log(Level.INFO,"deposit " + depositAmount + " in account:" + accountId+"...");
        // log.info("withdraw " + withdrawAmount + " in account:" + accountId + " (lraId:" + lraId + ")...");
        // log.log(Level.INFO,"withdraw " + withdrawAmount + " in account:" + accountId + " (lraId:" + slraId + ")...");
        String slraId=lraId.get().toString();
        // log.info("withdraw " + depositAmount + " in account:" + accountId + " (lraId:" + lraId + ")...");    


        log.info("...deposit " + depositAmount + " in account:" + accountId
                + " (lraId:" + lraId + ") finished (in pending state)");
        // Optional<Account> account = AccountTransferDAO.instance().getAccountForAccountId(accountId);
        Optional<Account> account = dao.getAccountForAccountId(accountId);
        if (account.isEmpty()) {
            log.info("deposit failed: account does not exist");
            // AccountTransferDAO.instance().saveJournal(
                dao.saveAndFlushJournal(
                    new Journal(
                            DEPOSIT,
                            accountId,
                            0,
                            slraId,
                            AccountTransferDAO.getStatusString(ParticipantStatus.Active)
                    )
            );
            return Response.ok("deposit failed: account does not exist").build();
        }
        // AccountTransferDAO.instance().saveJournal(
            dao.saveAndFlushJournal(
                new Journal(
                        DEPOSIT,
                        accountId,
                        depositAmount,
                        slraId,
                        AccountTransferDAO.getStatusString(ParticipantStatus.Active)
                )
        );
        log.log(Level.FINEST,"Journal Flushed.. ");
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
        //JOI
        // Journal journal = AccountTransferDAO.instance().getJournalForLRAid(lraId, DEPOSIT);
        Journal journal = dao.getJournalForLRAid(lraId, DEPOSIT);
        // Optional<Account> account = AccountTransferDAO.instance().getAccountForJournal(journal);
        Optional<Account> account = dao.getAccountForJournal(journal);

        // set this LRA participant's status to completing...
        journal.setLraState(AccountTransferDAO.getStatusString(ParticipantStatus.Completing));

        // update the account balance and journal entry...
        account.get().setAccountBalance(account.get().getAccountBalance() + journal.getJournalAmount());
        // AccountTransferDAO.instance().saveAccount(account.get());
        dao.saveAccount(account.get());
        journal.setLraState(AccountTransferDAO.getStatusString(ParticipantStatus.Completed));
        // AccountTransferDAO.instance().saveJournal(journal);
        dao.saveJournal(journal);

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

        // Journal journal = AccountTransferDAO.instance().getJournalForLRAid(lraId, DEPOSIT);
        Journal journal = dao.getJournalForLRAid(lraId, DEPOSIT);
        journal.setLraState(AccountTransferDAO.getStatusString(ParticipantStatus.Compensated));
        // AccountTransferDAO.instance().saveJournal(journal);
        dao.saveJournal(journal);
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

        // return AccountTransferDAO.instance().status(lraId, DEPOSIT);
        return dao.status(lraId, DEPOSIT);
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
        // AccountTransferDAO.instance().afterLRA(lraId, status, DEPOSIT);
        dao.afterLRA(lraId, status, DEPOSIT);
        return Response.ok("").build();
    }
}
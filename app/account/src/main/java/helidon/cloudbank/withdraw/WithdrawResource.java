package helidon.cloudbank.withdraw;

import helidon.cloudbank.account.Account;
import helidon.cloudbank.journal.Journal;
import helidon.cloudbank.account.AccountTransferDAO;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
// import org.slf4j.Logger;
// import org.slf4j.LoggerFactory;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;


import org.eclipse.microprofile.lra.annotation.*;
import org.eclipse.microprofile.lra.annotation.ws.rs.LRA;

import java.math.BigDecimal;
import java.net.URI;
import java.util.Optional;

import static org.eclipse.microprofile.lra.annotation.ws.rs.LRA.*;

@Path("/withdraw")
@RequestScoped
// @ApplicationScoped
public class WithdrawResource {
    
    public static final String WITHDRAW = "WITHDRAW";
    private static final Logger log = Logger.getLogger(WithdrawResource.class.getName());     
// JOI
    // @Inject
    private final AccountTransferDAO dao;
    
    @Inject
    public WithdrawResource(AccountTransferDAO dao){
        this.dao =dao;
    }

    /**
     * Reduce account balance by given amount and write journal entry re the same.
     * Both actions in same local tx
     */
    @POST
    @LRA(value = LRA.Type.MANDATORY, end = false)  
    //JOI :  Changed String lraID to URI lraID
    @Consumes(MediaType.APPLICATION_JSON)
    public Response withdraw(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) Optional<URI> lraId, AccountOperation operation) {
    // public Response withdraw(@HeaderParam("LRA_HTTP_CONTEXT_HEADER") String lraId,
                            //  @QueryParam("accountId") long accountId,
                            //  @QueryParam("amount") long withdrawAmount) {

        // JOI gross casting.. 
        long  accountId = operation.account();
        long withdrawAmount = operation.amount();
        log.log(Level.INFO,"withdraw " + withdrawAmount + " in account:" + accountId+"...");
        // log.info("withdraw " + withdrawAmount + " in account:" + accountId + " (lraId:" + lraId + ")...");
        // log.log(Level.INFO,"withdraw " + withdrawAmount + " in account:" + accountId + " (lraId:" + slraId + ")...");
        String slraId=lraId.get().toString();
        log.info("withdraw " + withdrawAmount + " in account:" + accountId + " (lraId:" + lraId + ")...");
        // Optional<Account> account = AccountTransferDAO.instance().getAccountForAccountId(accountId);
        Optional<Account> account = dao.getAccountForAccountId(accountId);
        if (account.isEmpty()) {
            log.info("withdraw failed: account does not exist");
            // AccountTransferDAO.instance().saveJournal(
            dao.saveAndFlushJournal(    
                    new Journal(
                            WITHDRAW,
                            accountId,
                            0,
                            slraId,
                            AccountTransferDAO.getStatusString(ParticipantStatus.Active)));
            return Response.ok("withdraw failed: account does not exist").build();
        }

        if (account.get().getAccountBalance() < withdrawAmount) {
            log.info("withdraw failed: insufficient funds");
            // AccountTransferDAO.instance().saveJournal(
                dao.saveAndFlushJournal(
                    new Journal(
                            WITHDRAW,
                            accountId,
                            0,
                            slraId,
                            AccountTransferDAO.getStatusString(ParticipantStatus.Active)));
            return Response.ok("withdraw failed: insufficient funds").build();
        }
        log.info("withdraw current balance:" + account.get().getAccountBalance()
                + " new balance:" + (account.get().getAccountBalance() - withdrawAmount));
        account.get().setAccountBalance(account.get().getAccountBalance() - withdrawAmount);
        // AccountTransferDAO.instance().saveAccount(account.get());
        dao.saveAccount(account.get());
        // AccountTransferDAO.instance().saveJournal(
        dao.saveAndFlushJournal(
                new Journal(
                        WITHDRAW,
                        accountId,
                        withdrawAmount,
                        slraId,
                        AccountTransferDAO.getStatusString(ParticipantStatus.Active)));
        return Response.ok("withdraw succeeded").build();
    }

    /**
     * Update LRA state. Do nothing else.
     */
    @PUT
    @Path("/complete")
    @Complete
    public Response completeWork(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) String lraId) throws Exception {
        log.info("withdraw complete called for LRA : " + lraId);
        // Journal journal = AccountTransferDAO.instance().getJournalForLRAid(lraId, WITHDRAW);
        Journal journal = dao.getJournalForLRAid(lraId, WITHDRAW);
        journal.setLraState(AccountTransferDAO.getStatusString(ParticipantStatus.Completed));
        // AccountTransferDAO.instance().saveJournal(journal);
        dao.saveJournal(journal);
        return Response.ok(ParticipantStatus.Completed.name()).build();
    }

    /**
     * Read the journal and increase the balance by the previous withdraw amount.
     * before the LRA
     */
    @PUT
    @Path("/compensate")
    @Compensate
    // public Response compensateWork(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) String lraId)
    public Response compensateWork(@HeaderParam(LRA_HTTP_CONTEXT_HEADER)  Optional<URI> lraId)
            throws Exception {
        log.info("Account withdraw compensate() called for LRA : " + lraId.get().toString());
        // Journal journal = AccountTransferDAO.instance().getJournalForLRAid(lraId, WITHDRAW);
        Journal journal = dao.getJournalForLRAid(lraId.get().toString(), WITHDRAW);
        journal.setLraState(AccountTransferDAO.getStatusString(ParticipantStatus.Compensating));
        // Optional<Account> account = AccountTransferDAO.instance().getAccountForAccountId(journal.getAccountId());
        Optional<Account> account = dao.getAccountForAccountId(journal.getAccountId());
        if (!account.isEmpty()) {

            account.get().setAccountBalance(account.get().getAccountBalance() + journal.getJournalAmount());
            // AccountTransferDAO.instance().saveAccount(account.get());
            dao.saveAccount(account.get());
        }
        journal.setLraState(AccountTransferDAO.getStatusString(ParticipantStatus.Compensated));
        // AccountTransferDAO.instance().saveJournal(journal);
        // dao.saveJournal(journal); 
        dao.saveJournal(journal);
        return Response.ok(ParticipantStatus.Compensated.name()).build();
    }


    public Response status(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) String lraId,
                                                    @HeaderParam(LRA_HTTP_PARENT_CONTEXT_HEADER) String parentLRA) throws Exception {
        // return AccountTransferDAO.instance().status(lraId, WITHDRAW);
        return dao.status(lraId,WITHDRAW);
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
        // AccountTransferDAO.instance().afterLRA(lraId, status, WITHDRAW);
        dao.afterLRA(lraId, status, WITHDRAW);
        return Response.ok("").build();
    }

    public record AccountOperation(long amount, long account) {
        
    }
}

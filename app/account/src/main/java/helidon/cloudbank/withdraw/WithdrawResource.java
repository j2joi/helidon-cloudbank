package helidon.cloudbank.withdraw;

import helidon.cloudbank.account.Account;
import helidon.cloudbank.journal.Journal;
import helidon.cloudbank.account.AccountTransferDAO;
import jakarta.ws.rs.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import jakarta.ws.rs.core.Response;


import org.eclipse.microprofile.lra.annotation.*;
import org.eclipse.microprofile.lra.annotation.ws.rs.LRA;

import java.util.Optional;

import static org.eclipse.microprofile.lra.annotation.ws.rs.LRA.*;

@Path("/withdraw")

public class WithdrawResource {

    public static final String WITHDRAW = "WITHDRAW";
    Logger log = LoggerFactory.getLogger(helidon.cloudbank.withdraw.WithdrawResource.class.getName());

    /**
     * Reduce account balance by given amount and write journal entry re the same.
     * Both actions in same local tx
     */
    @POST
    @LRA(value = LRA.Type.MANDATORY, end = false)
    public Response withdraw(@HeaderParam("LRA_HTTP_CONTEXT_HEADER") String lraId,
                             @QueryParam("accountId") long accountId,
                             @QueryParam("amount") long withdrawAmount) {
        log.info("withdraw " + withdrawAmount + " in account:" + accountId + " (lraId:" + lraId + ")...");
        Optional<Account> account = AccountTransferDAO.instance().getAccountForAccountId(accountId);
        if (account.isEmpty()) {
            log.info("withdraw failed: account does not exist");
            AccountTransferDAO.instance().saveJournal(
                    new Journal(
                            WITHDRAW,
                            accountId,
                            0,
                            lraId,
                            AccountTransferDAO.getStatusString(ParticipantStatus.Active)));
            return Response.ok("withdraw failed: account does not exist").build();
        }

        if (account.get().getAccountBalance() < withdrawAmount) {
            log.info("withdraw failed: insufficient funds");
            AccountTransferDAO.instance().saveJournal(
                    new Journal(
                            WITHDRAW,
                            accountId,
                            0,
                            lraId,
                            AccountTransferDAO.getStatusString(ParticipantStatus.Active)));
            return Response.ok("withdraw failed: insufficient funds").build();
        }
        log.info("withdraw current balance:" + account.get().getAccountBalance()
                + " new balance:" + (account.get().getAccountBalance() - withdrawAmount));
        account.get().setAccountBalance(account.get().getAccountBalance() - withdrawAmount);
        AccountTransferDAO.instance().saveAccount(account.get());
        AccountTransferDAO.instance().saveJournal(
                new Journal(
                        WITHDRAW,
                        accountId,
                        withdrawAmount,
                        lraId,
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
        Journal journal = AccountTransferDAO.instance().getJournalForLRAid(lraId, WITHDRAW);
        journal.setLraState(AccountTransferDAO.getStatusString(ParticipantStatus.Completed));
        AccountTransferDAO.instance().saveJournal(journal);
        return Response.ok(ParticipantStatus.Completed.name()).build();
    }

    /**
     * Read the journal and increase the balance by the previous withdraw amount.
     * before the LRA
     */
    @PUT
    @Path("/compensate")
    @Compensate
    public Response compensateWork(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) String lraId)
            throws Exception {
        log.info("Account withdraw compensate() called for LRA : " + lraId);
        Journal journal = AccountTransferDAO.instance().getJournalForLRAid(lraId, WITHDRAW);
        journal.setLraState(AccountTransferDAO.getStatusString(ParticipantStatus.Compensating));
        Optional<Account> account = AccountTransferDAO.instance().getAccountForAccountId(journal.getAccountId());
        if (!account.isEmpty()) {

            account.get().setAccountBalance(account.get().getAccountBalance() + journal.getJournalAmount());
            AccountTransferDAO.instance().saveAccount(account.get());
        }
        journal.setLraState(AccountTransferDAO.getStatusString(ParticipantStatus.Compensated));
        AccountTransferDAO.instance().saveJournal(journal);
        return Response.ok(ParticipantStatus.Compensated.name()).build();
    }


    public Response status(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) String lraId,
                                                    @HeaderParam(LRA_HTTP_PARENT_CONTEXT_HEADER) String parentLRA) throws Exception {
        return AccountTransferDAO.instance().status(lraId, WITHDRAW);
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
        AccountTransferDAO.instance().afterLRA(lraId, status, WITHDRAW);
        return Response.ok("").build();
    }
}

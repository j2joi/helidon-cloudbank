package helidon.cloudbank.withdraw;

import java.math.BigDecimal;
import java.net.URI;
import java.util.Optional;
import java.util.logging.Logger;

import org.eclipse.microprofile.lra.annotation.AfterLRA;
import org.eclipse.microprofile.lra.annotation.Compensate;
import org.eclipse.microprofile.lra.annotation.Complete;
import org.eclipse.microprofile.lra.annotation.ParticipantStatus;
import org.eclipse.microprofile.lra.annotation.ws.rs.LRA;
import static org.eclipse.microprofile.lra.annotation.ws.rs.LRA.LRA_HTTP_CONTEXT_HEADER;
import static org.eclipse.microprofile.lra.annotation.ws.rs.LRA.LRA_HTTP_ENDED_CONTEXT_HEADER;
import static org.eclipse.microprofile.lra.annotation.ws.rs.LRA.LRA_HTTP_PARENT_CONTEXT_HEADER;

import helidon.cloudbank.account.Account;
import helidon.cloudbank.account.AccountTransferDAO;
import helidon.cloudbank.journal.Journal;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/withdraw")
@RequestScoped
// @ApplicationScoped
public class WithdrawResource {

    public static final String WITHDRAW = "WITHDRAW";
    private static final Logger logger = Logger.getLogger(WithdrawResource.class.getName());

    private final AccountTransferDAO dao;

    @Inject
    public WithdrawResource(AccountTransferDAO dao) {
        this.dao = dao;
    }

    /**
     * Reduce account balance by given amount and write journal entry re the
     * same. Both actions in same local tx
     *
     * @param lraId
     * @param operation
     * @return Response
     */
    @POST
    @LRA(value = LRA.Type.MANDATORY, end = false)
    @Consumes(MediaType.APPLICATION_JSON)
    public Response withdraw(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) Optional<URI> lraId, AccountOperation operation) {
        long accountId = operation.account();
        BigDecimal withdrawAmount = BigDecimal.valueOf(operation.amount());

        String slraId = lraId.get().toString();
        logger.info(String.format("Action %s: Withdrawing $%s from %s", slraId, withdrawAmount, accountId));

        Optional<Account> account = dao.getAccountForAccountId(accountId);
        if (account.isEmpty()) {
            logger.info(String.format("Withdraw failed: Account %s does not exist.", accountId));
            dao.saveAndFlushJournal(
                    new Journal(
                            WITHDRAW,
                            accountId,
                            0,
                            slraId,
                            AccountTransferDAO.getStatusString(ParticipantStatus.Active)));
            return Response.ok("Withdraw failed: account does not exist").build();
        }

        if (account.get().getAccountBalance().compareTo(withdrawAmount) < 0) {
            logger.info(String.format("Insufficient funds in account %s.", accountId));
            dao.saveAndFlushJournal(
                    new Journal(
                            WITHDRAW,
                            accountId,
                            0,
                            slraId,
                            AccountTransferDAO.getStatusString(ParticipantStatus.Active)));
            return Response.ok("withdraw failed: insufficient funds").build();
        }
        logger.info(String.format("Origin account current balance: %s, new balance:", account.get().getAccountBalance(), (account.get().getAccountBalance().subtract(withdrawAmount))));

        account.get().setAccountBalance(account.get().getAccountBalance().subtract(withdrawAmount));

        dao.saveAccount(account.get());

        dao.saveAndFlushJournal(
                new Journal(
                        WITHDRAW,
                        accountId,
                        withdrawAmount.longValue(),
                        slraId,
                        AccountTransferDAO.getStatusString(ParticipantStatus.Active)));
        return Response.ok("withdraw succeeded").build();
    }

    /**
     * Update LRA state. Do nothing else.
     *
     * @param lraId
     * @return
     * @throws java.lang.Exception
     */
    @PUT
    @Path("/complete")
    @Complete
    public Response completeWork(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) String lraId) throws Exception {

        logger.info(String.format("Withdraw complete called for LRA %s", lraId));

        Journal journal = dao.getJournalForLRAid(lraId, WITHDRAW);
        journal.setLraState(AccountTransferDAO.getStatusString(ParticipantStatus.Completed));

        dao.saveJournal(journal);
        return Response.ok(ParticipantStatus.Completed.name()).build();
    }

    /**
     * Read the journal and increase the balance by the previous withdraw
     * amount. before the LRA
     *
     * @param lraId
     * @return
     * @throws java.lang.Exception
     */
    @PUT
    @Path("/compensate")
    @Compensate
    public Response compensateWork(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) Optional<URI> lraId)
            throws Exception {

        logger.info(String.format("Account withdraw compensate() called for LRA: %s", lraId.get().toString()));

        Journal journal = dao.getJournalForLRAid(lraId.get().toString(), WITHDRAW);
        journal.setLraState(AccountTransferDAO.getStatusString(ParticipantStatus.Compensating));

        Optional<Account> account = dao.getAccountForAccountId(journal.getAccountId());
        if (!account.isEmpty()) {

            account.get().setAccountBalance(account.get().getAccountBalance().add(BigDecimal.valueOf(journal.getJournalAmount())));

            dao.saveAccount(account.get());
        }
        journal.setLraState(AccountTransferDAO.getStatusString(ParticipantStatus.Compensated));

        dao.saveJournal(journal);
        return Response.ok(ParticipantStatus.Compensated.name()).build();
    }

    public Response status(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) String lraId,
            @HeaderParam(LRA_HTTP_PARENT_CONTEXT_HEADER) String parentLRA) throws Exception {

        return dao.status(lraId, WITHDRAW);
    }

    /**
     * Delete journal entry for LRA.
     *
     * @param lraId
     * @param status
     * @return
     * @throws java.lang.Exception
     */
    @PUT
    @Path("/after")
    @Consumes("text/plain")
    @AfterLRA
    public Response afterLRA(@HeaderParam(LRA_HTTP_ENDED_CONTEXT_HEADER) String lraId,
            String status) throws Exception {
        logger.info(String.format("After LRA Called: %s", lraId));

        dao.afterLRA(lraId, status, WITHDRAW);
        return Response.ok("").build();
    }

    public record AccountOperation(long amount, long account) {

    }
}

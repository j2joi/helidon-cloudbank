package helidon.cloudbank.account.rest;

import java.math.BigDecimal;
import java.net.URI;
import java.util.Optional;
import java.util.logging.Logger;

import helidon.cloudbank.account.mapper.JournalMapper;
import helidon.cloudbank.account.svc.AccountService;
import helidon.cloudbank.account.svc.JournalService;
import helidon.cloudbank.dto.AccountDto;
import helidon.cloudbank.dto.JournalDto;
import org.eclipse.microprofile.lra.annotation.AfterLRA;
import org.eclipse.microprofile.lra.annotation.Compensate;
import org.eclipse.microprofile.lra.annotation.Complete;
import org.eclipse.microprofile.lra.annotation.ParticipantStatus;
import org.eclipse.microprofile.lra.annotation.ws.rs.LRA;
import static org.eclipse.microprofile.lra.annotation.ws.rs.LRA.LRA_HTTP_CONTEXT_HEADER;
import static org.eclipse.microprofile.lra.annotation.ws.rs.LRA.LRA_HTTP_ENDED_CONTEXT_HEADER;
import static org.eclipse.microprofile.lra.annotation.ws.rs.LRA.LRA_HTTP_PARENT_CONTEXT_HEADER;

import helidon.cloudbank.account.model.Journal;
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

    private final AccountService acctsvc;
    private final JournalService jrnlsvc;

    @Inject
    public WithdrawResource(AccountService acctsvc, JournalService jrnlsvc) {

        this.acctsvc = acctsvc;
        this.jrnlsvc = jrnlsvc;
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

        Optional<AccountDto> account = acctsvc.getAccountForAccountId(accountId);
        if (account.isEmpty()) {
            logger.info(String.format("Withdraw failed: Account %s does not exist.", accountId));
            JournalDto jrnlDto = JournalMapper.INSTANCE.journalToJournalDto(
                    new Journal(
                        WITHDRAW,
                        accountId,
                        0,
                        slraId,
                        JournalService.getStatusString(ParticipantStatus.Active)));
            jrnlsvc.save(jrnlDto);
            return Response.ok("Withdraw failed: account does not exist").build();
        }

        if (account.get().getAccountBalance().compareTo(withdrawAmount) < 0) {
            logger.info(String.format("Insufficient funds in account %s.", accountId));
            JournalDto jrnlDto = JournalMapper.INSTANCE.journalToJournalDto(
                    new Journal(
                            WITHDRAW,
                            accountId,
                            0,
                            slraId,
                            JournalService.getStatusString(ParticipantStatus.Active)));
            jrnlsvc.save(jrnlDto);
            return Response.ok("withdraw failed: insufficient funds").build();
        }
        logger.info(String.format("Origin account current balance: %s, new balance: %s",
                account.get().getAccountBalance(),
                (account.get().getAccountBalance().subtract(withdrawAmount))));

        account.get()
                .setAccountBalance(
                        account.get().getAccountBalance().subtract(withdrawAmount));

        acctsvc.saveAccount(account.get());

        jrnlsvc.saveAndFlush(
                JournalMapper.INSTANCE.journalToJournalDto(
                    new Journal(
                        WITHDRAW,
                        accountId,
                        withdrawAmount.longValue(),
                        slraId,
                        JournalService.getStatusString(ParticipantStatus.Active))));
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

        JournalDto journal = jrnlsvc.getJournalForLRAid(lraId, WITHDRAW);
        journal.setLraState(JournalService.getStatusString(ParticipantStatus.Completed));

        jrnlsvc.save(journal);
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

        JournalDto journal = jrnlsvc.getJournalForLRAid(lraId.get().toString(), WITHDRAW);
        journal.setLraState(JournalService.getStatusString(ParticipantStatus.Compensating));

        Optional<AccountDto> account = acctsvc.getAccountForAccountId(journal.getAccountId());
        if (account.isPresent()) {

            account.get().setAccountBalance(
                    account.get().getAccountBalance().add(journal.getJournalAmount()));

            acctsvc.saveAccount(account.get());
        }
        journal.setLraState(JournalService.getStatusString(ParticipantStatus.Compensated));

        jrnlsvc.save(journal);
        return Response.ok(ParticipantStatus.Compensated.name()).build();
    }

    public Response status(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) String lraId,
            @HeaderParam(LRA_HTTP_PARENT_CONTEXT_HEADER) String parentLRA) throws Exception {

        return Response.ok(jrnlsvc.status(lraId, WITHDRAW)).build();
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

        jrnlsvc.afterLRA(lraId, status, WITHDRAW);
        return Response.ok("").build();
    }

    public record AccountOperation(long amount, long account) {

    }
}

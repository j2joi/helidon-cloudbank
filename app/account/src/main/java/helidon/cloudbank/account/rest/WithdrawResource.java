// Copyright (c) 2024 Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl.

package helidon.cloudbank.account.rest;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.lang.System.Logger;
import java.net.URI;
import java.util.Optional;

import org.eclipse.microprofile.lra.annotation.AfterLRA;
import org.eclipse.microprofile.lra.annotation.Compensate;
import org.eclipse.microprofile.lra.annotation.Complete;
import org.eclipse.microprofile.lra.annotation.ParticipantStatus;
import org.eclipse.microprofile.lra.annotation.ws.rs.LRA;
import static org.eclipse.microprofile.lra.annotation.ws.rs.LRA.LRA_HTTP_CONTEXT_HEADER;
import static org.eclipse.microprofile.lra.annotation.ws.rs.LRA.LRA_HTTP_ENDED_CONTEXT_HEADER;
import static org.eclipse.microprofile.lra.annotation.ws.rs.LRA.LRA_HTTP_PARENT_CONTEXT_HEADER;
import org.eclipse.microprofile.metrics.annotation.Counted;

import helidon.cloudbank.account.rest.filters.Log;
import helidon.cloudbank.account.svc.AccountTransferService;
import helidon.cloudbank.dto.AccountOperationDto;
import helidon.cloudbank.dto.JournalDto;

@Path("/withdraw")
@RequestScoped
@Counted(name = "total_withdrawals", description="Displays aggregated metrics for withdrawal API")
public class WithdrawResource {

    private static final Logger logger = System.getLogger(WithdrawResource.class.getName());

    private final AccountTransferService service;

    @Inject
    public WithdrawResource(AccountTransferService service) {
        this.service = service;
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
    @Log
    @Counted(absolute = true,  name="perform_withdrawal", description="Displays the number of times the Withdrawal API has been invoked")
    public Response withdraw(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) Optional<URI> lraId, AccountOperationDto operation) {
        try {
            String slraId = lraId.get().toString();
            AccountOperationDto txDetails = new AccountOperationDto(operation.amount(), operation.accountId(), slraId);
            service.withdraw(txDetails).orElseThrow(() -> new WebApplicationException("failed Transaction"));
            String[] txId = slraId.split("/");
            return Response.ok(String.format("txId: %s", txId[txId.length - 1])).build();
        } catch (Exception e) {
            logger.log(Logger.Level.ERROR,
                    String.format("Operation Details %s", operation), e);
            return Response.status(Response.Status.BAD_REQUEST.getStatusCode(), e.getMessage()).build();
        }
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
    @Log
    @Counted(absolute = true,  name="complete_withdrawal", description="Displays the number of times a withdrawal has successfully completed")
    public Response completeWork(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) String lraId) throws Exception {

        logger.log(Logger.Level.INFO,
                String.format("Withdraw complete called for LRA %s", lraId));

        JournalDto journal = service.getJournalForLRAid(lraId, AccountTransferService.WITHDRAW);

        journal = journal.withLraState(AccountTransferService.getStatusString(ParticipantStatus.Completed));

        service.saveJournal(journal);
        return Response.ok(ParticipantStatus.Completed.name()).build();
    }

    /**
     * Read the journal and increase the balance by the previous withdraw
     * amount. before the LRA
     *
     * @param lraId
     * @return
     */
    @PUT
    @Path("/compensate")
    @Compensate
    @Log
    @Counted(absolute = true,  name="compensate_withdrawal", description="Displays the number of times a withdrawal has been compensated")    
    public Response compensateWork(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) Optional<URI> lraId) {
        try {
            logger.log(Logger.Level.INFO,
                    String.format("Account withdraw compensate() called for LRA: %s", lraId.get().toString()));
            AccountOperationDto operation = new AccountOperationDto(lraId.get().toString());
            service.compensate(operation);
            return Response.ok(ParticipantStatus.Compensated.name()).build();
        } catch (Exception e) {
            logger.log(Logger.Level.ERROR,
                    String.format("Failed to compensateWork %s", lraId.get().toString(), e));
            return Response.status(Response.Status.BAD_REQUEST.getStatusCode()).build();
        }
    }

    @Log
    public Response status(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) String lraId,
            @HeaderParam(LRA_HTTP_PARENT_CONTEXT_HEADER) String parentLRA) throws Exception {

        return Response.ok(service.status(lraId, AccountTransferService.WITHDRAW)).build();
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
    @Log
    public Response afterLRA(@HeaderParam(LRA_HTTP_ENDED_CONTEXT_HEADER) String lraId,
            String status) throws Exception {
        JournalDto journal = new JournalDto(AccountTransferService.WITHDRAW, lraId, status);
        service.afterLRA(journal);
        return Response.ok().build();
    }
}

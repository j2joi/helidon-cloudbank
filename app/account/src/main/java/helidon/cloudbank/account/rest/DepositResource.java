// Copyright (c) 2024 Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl.

package helidon.cloudbank.account.rest;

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

import java.lang.System.Logger;
import java.net.URI;
import java.util.Optional;

import org.eclipse.microprofile.lra.annotation.AfterLRA;
import org.eclipse.microprofile.lra.annotation.Compensate;
import org.eclipse.microprofile.lra.annotation.Complete;
import org.eclipse.microprofile.lra.annotation.ParticipantStatus;
import org.eclipse.microprofile.lra.annotation.Status;
import org.eclipse.microprofile.lra.annotation.ws.rs.LRA;
import static org.eclipse.microprofile.lra.annotation.ws.rs.LRA.LRA_HTTP_CONTEXT_HEADER;
import static org.eclipse.microprofile.lra.annotation.ws.rs.LRA.LRA_HTTP_ENDED_CONTEXT_HEADER;
import static org.eclipse.microprofile.lra.annotation.ws.rs.LRA.LRA_HTTP_PARENT_CONTEXT_HEADER;
import org.eclipse.microprofile.metrics.annotation.Counted;

import helidon.cloudbank.account.svc.AccountTransferService;
import helidon.cloudbank.dto.AccountOperationDto;
import helidon.cloudbank.dto.JournalDto;

@RequestScoped
@Path("/deposit")
@Counted(name = "total_deposits", description="Displays aggregated metrics for deposit API")
public class DepositResource {

    
//     private final JournalService jrnlSvc;
//     private final AccountService acctSvc;
    private final AccountTransferService service;
    private static final Logger logger = System.getLogger(DepositResource.class.getName());

    @Inject
    public DepositResource(AccountTransferService service) {
        this.service = service;
    }

    /**
     * Write journal entry re deposit amount. Do not increase actual bank
     * account amount
     * @param lraId
     * @param operation
     * @return Response
     */
    @POST
    @LRA(value = LRA.Type.MANDATORY, end = false)
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @Counted(absolute = true,  name="perform_deposit", description="Displays the number of times the Deposit API has been invoked")
    public Response deposit(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) Optional<URI> lraId, AccountOperationDto operation) {
        // long accountId = operation.accountId();
        // BigDecimal depositAmount = operation.amount();
        // String slraId = "unknown";
        // if (lraId.isPresent())
        //     slraId = lraId.get().toString();

        // logger.log(Logger.Level.INFO,
        //         String.format("Action %s: depositing %s into account %s",
        //                 slraId, depositAmount.toString(), accountId));

        // logger.log(Logger.Level.INFO,
        //         String.format("Action %s deposit operation details %s", slraId, operation));
        
        service.deposit(new AccountOperationDto(operation.amount(),operation.accountId(),lraId.get().toString()));
        return Response.ok("deposit succeeded").build();
    }

    /**
     * Increase balance amount as recorded in journal during deposit call.
     * Update LRA state to ParticipantStatus.Completed.
     * @param lraId
     * @return Response
     * @throws java.lang.Exception
     */
    @PUT
    @Path("/complete")
    @Complete
    @Counted(absolute = true,  name="complete_deposit", description="Displays the number of times a deposit has successfully completed")
    public Response completeWork(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) String lraId) throws Exception {
        logger.log(Logger.Level.INFO,
                String.format("Action %s: Deposit complete .", lraId));

        service.updateAccountandJournal(lraId);
        // set this LRA participant's status to complete...
        return Response.ok(ParticipantStatus.Completed.name()).build();
    }

    /**
     * Update LRA state to ParticipantStatus.Compensated.
     * @param lraId
     * @return Response
     * @throws java.lang.Exception
     */
    @PUT
    @Path("/compensate")
    @Compensate
    @Counted(absolute = true,  name="compensate_deposit", description="Displays the number of times a deposit has been compensated")        
    public Response compensateWork(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) String lraId)
            throws Exception {
        logger.log(Logger.Level.INFO,
                String.format("Action %s: Deposit compensate .", lraId));

        // Journal journal = AccountTransferDAO.instance().getJournalForLRAid(lraId,
        // DEPOSIT);
        JournalDto journal = service.getJournalForLRAid(lraId, AccountTransferService.DEPOSIT);
        // Journal jrnl = JournalMapper.INSTANCE.dtoToJournal(journal);
        journal= journal.withLraState(AccountTransferService.getStatusString(ParticipantStatus.Compensated));
        service.saveJournal(journal);
        return Response.ok(ParticipantStatus.Compensated.name()).build();
    }

    /**
     * Return status.
     * @param lraId
     * @param parentLRA
     * @return Response
     * @throws java.lang.Exception
     */
    @GET
    @Path("/status")
    @Produces("text/plain")
    @Status
    public Response status(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) String lraId,
            @HeaderParam(LRA_HTTP_PARENT_CONTEXT_HEADER) String parentLRA) throws Exception {

        logger.log(Logger.Level.INFO,
                String.format("Action %s: Status check .", lraId));
        
        return Response.ok(service.status(lraId, AccountTransferService.DEPOSIT).name())
                .status(Response.Status.OK.getStatusCode(),Response.Status.OK.getReasonPhrase())
                .build();

    }

    /**
     * Delete journal entry for LRA.
     * @param lraId
     * @param status
     * @return Response
     * @throws java.lang.Exception
     */
    @PUT
    @Path("/after")
    @Consumes("text/plain")
    @AfterLRA
    public Response afterLRA(@HeaderParam(LRA_HTTP_ENDED_CONTEXT_HEADER) String lraId,
            String status) throws Exception {
        JournalDto journal = new JournalDto( AccountTransferService.DEPOSIT, lraId, status);
        logger.log(Logger.Level.INFO,
                String.format("After LRA Called: %s", journal));

        service.afterLRA(journal);
        return Response.ok("").build();
    }
}

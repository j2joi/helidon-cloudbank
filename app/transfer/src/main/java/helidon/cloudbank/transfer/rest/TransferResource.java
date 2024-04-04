package helidon.cloudbank.transfer.rest;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.net.URI;
import java.time.temporal.ChronoUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.eclipse.microprofile.lra.annotation.ws.rs.LRA;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;

import helidon.cloudbank.svc.TransferService;
import helidon.cloudbank.transfer.dto.TransferOperation;

@Path("/transfer")
@ApplicationScoped
public class TransferResource {

    private static final Logger logger = Logger.getLogger(TransferResource.class.getName());

    private final TransferService transferSvc;

    @Inject
    public TransferResource(TransferService transferSvc) {
        this.transferSvc = transferSvc;
    }

    @PUT
    @Path("/start")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @LRA(value = LRA.Type.REQUIRES_NEW, timeLimit = 50, timeUnit = ChronoUnit.SECONDS, end = true)
    @Operation(summary = "Initiates a new transfer", description = "Allows a client to initiate a transfer between accounts")
    @RequestBody(
            name = "Start transfer between accounts",
            description = "",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = TransferOperation.class)
            )
    )
    @APIResponse(description = "Response from initiating a transfer")
    public Response createTransfer(@HeaderParam(LRA.LRA_HTTP_CONTEXT_HEADER) URI lraId, TransferOperation operation)
            throws InterruptedException {

        logger.log(Level.INFO, "Starting new LRA/transfer Id: {0}", lraId);

        // perform the transfer
        Response transferRes = transferSvc.startTransfer(lraId, operation);

        // logger.info(String.format("Transfer of %s from %s to %s succeeded", operation.amount(), operation.from(), operation.to()));
        return transferRes;
    }
}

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

import static java.lang.System.Logger.Level.DEBUG;
import static java.lang.System.Logger.Level.INFO;
import java.net.URI;
import java.time.temporal.ChronoUnit;

import org.eclipse.microprofile.lra.LRAResponse;
import org.eclipse.microprofile.lra.annotation.Compensate;
import org.eclipse.microprofile.lra.annotation.Complete;
import org.eclipse.microprofile.lra.annotation.ws.rs.LRA;
import org.eclipse.microprofile.metrics.annotation.Counted;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;

import helidon.cloudbank.transfer.dto.TransferOperationDto;
import helidon.cloudbank.transfer.svc.TransferService;


@Path("/transfer")
@ApplicationScoped
public class TransferResource {

    private static final System.Logger LOG = System.getLogger(TransferResource.class.getName());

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
                    schema = @Schema(implementation = TransferOperationDto.class)
            )
    )
    @APIResponse(description = "Response from initiating a transfer")
    @Counted(absolute = true,  name="create_transfer", description="Displays the number of times the transfer service has been initiated")
    public Response createTransfer(@HeaderParam(LRA.LRA_HTTP_CONTEXT_HEADER) URI lraId, TransferOperationDto operation)
            throws InterruptedException {

        LOG.log(INFO, "Starting new LRA/transfer Id: {0}. Operation Details: {1}", lraId,operation);

        // perform the transfer
        transferSvc.startTransfer(lraId, operation);

        LOG.log(DEBUG, "Transfer of {0} from {1} to {2} succeeded", operation.amount(),operation.fromAccountId(),operation.toAccountId());
        String[] txId = lraId.toString().split("/");
        return Response.ok(String.format("txId: %s",txId[txId.length-1])).build();
    }

    @Compensate
    public Response compensate(URI lraId) {
        LOG.log(INFO, "LRA id: {0} compensated", lraId);
        return LRAResponse.compensated();
    }

    @Complete
    public Response complete(URI lraId) {
        LOG.log(INFO, "LRA id: {0} completed", lraId);
        return LRAResponse.completed();
    }    
}

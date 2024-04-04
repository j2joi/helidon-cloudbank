package helidon.cloudbank.transfer.rest;

import java.net.URI;
import java.time.temporal.ChronoUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.eclipse.microprofile.lra.annotation.ws.rs.LRA;

import helidon.cloudbank.svc.TransferService;
import helidon.cloudbank.transfer.dto.TransferOperation;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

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
    public Response createTransfer(@HeaderParam(LRA.LRA_HTTP_CONTEXT_HEADER) URI lraId, TransferOperation operation)
            throws InterruptedException {

        logger.log(Level.INFO, "Starting new LRA/transfer Id: {0}", lraId);

        // perform the transfer
        Response transferRes = transferSvc.startTransfer(lraId, operation);

        // logger.info(String.format("Transfer of %s from %s to %s succeeded", operation.amount(), operation.from(), operation.to()));
        return transferRes;
    }
}

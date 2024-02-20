package helidon.cloudbank.transfer;

import java.net.URI;
import java.time.temporal.ChronoUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.eclipse.microprofile.lra.LRAResponse;
import org.eclipse.microprofile.lra.annotation.Compensate;
import org.eclipse.microprofile.lra.annotation.ws.rs.LRA;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/transfer")
public class TransferResource {

    private static final Logger logger = Logger.getLogger(TransferResource.class.getName());

    private final TransferProvider transferProvider;

    @Inject
    public TransferResource(TransferProvider transferProvider) {
        this.transferProvider = transferProvider;
    }

    // for testing urls
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response getDefaultMessage() {
        return Response.ok(transferProvider.getDepositUrl() + "" + transferProvider.getWithdrawUrl()).build();
    }

    @PUT
    @Path("/start")
    @LRA(value = LRA.Type.REQUIRES_NEW, timeLimit = 500, timeUnit = ChronoUnit.MILLIS, end = false)
    @Produces(MediaType.APPLICATION_JSON)
    public Response createTransfer(@HeaderParam(LRA.LRA_HTTP_CONTEXT_HEADER) URI lraId,
            @PathParam("fromAccount") long fromAccount,
            @PathParam("toAccount") long toAccount,
            @PathParam("amount") double amount) throws InterruptedException {

        logger.log(Level.INFO, "Started new LRA/transfer Id: {0}", lraId);

        // perform the transfer
        withdraw(fromAccount, amount);
        deposit(toAccount, amount);

        // logger.info(String.format("Transfer of %s from %s to %s failed", amount, fromAccount, toAccount));

        //TODO: add transfer status
        return Response.ok().build();
    }
    
    private void withdraw(long fromAccount, double amount) {

        logger.info(String.format("Withdrawing %s from %s", amount, fromAccount));

        // Response fromAccountDecrease = ClientBuilder.newBuilder().build()
        //         .target("/decrease")
        //         .request()
        //         .put(null);

        //call withdraw url here
    }

    private void deposit(long toAccount, double amount) {

        logger.info(String.format("Depositing %s from %s", amount, toAccount));

        // Response toAccountIncrease = ClientBuilder.newBuilder().build()
        // .target("/increase")
        // .request()
        // .put(null);
        //call withdraw url here
    }
    
    @Compensate
    public Response compensate(URI lraId) {
        logger.log(Level.SEVERE, "LRA id: {0} compensated", lraId);
        return LRAResponse.compensated();
    }

}

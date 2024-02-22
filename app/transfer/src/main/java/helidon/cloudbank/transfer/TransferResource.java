package helidon.cloudbank.transfer;

import java.net.URI;
import java.time.temporal.ChronoUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.eclipse.microprofile.lra.LRAResponse;
import org.eclipse.microprofile.lra.annotation.Compensate;
import org.eclipse.microprofile.lra.annotation.ws.rs.LRA;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/transfer")
@ApplicationScoped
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
    @LRA(value = LRA.Type.REQUIRES_NEW, timeLimit = 100, timeUnit = ChronoUnit.MILLIS, end = false)
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response createTransfer(@HeaderParam(LRA.LRA_HTTP_CONTEXT_HEADER) URI lraId,
            @PathParam("fromAccount") long fromAccount,
            @PathParam("toAccount") long toAccount,
            @PathParam("amount") double amount) throws InterruptedException {

        logger.log(Level.INFO, "Started new LRA/transfer Id: {0}", lraId);

        // perform the transfer
        try {
            Response withdrawRes = withdraw(fromAccount, amount);
            if (withdrawRes.getStatusInfo().getFamily() != Response.Status.Family.SUCCESSFUL) {
                return Response.status(withdrawRes.getStatusInfo().getStatusCode())
                        .tag("Withdrawal failed.")
                        .build();
            }

            Response depositRes = deposit(toAccount, amount);
            if (depositRes.getStatusInfo().getFamily() != Response.Status.Family.SUCCESSFUL) {
                return Response.status(withdrawRes.getStatusInfo().getStatusCode())
                        .tag("Deposit failed.")
                        .build();
            }
        } catch (Exception e) {
            return Response.ok().status(Response.Status.INTERNAL_SERVER_ERROR).build();
        }

        logger.info(String.format("Transfer of %s from %s to %s succeeded", amount, fromAccount, toAccount));
        return Response.ok().build();
    }

    private Response withdraw(long fromAccount, double amount) {

        logger.info(String.format("Withdrawing %s from %s", amount, fromAccount));

        //TODO pass amount and fromAccount
        Response withdrawRes = ClientBuilder.newBuilder().build()
                .target(transferProvider.getWithdrawUrl())
                .request()
                .put(null);
        if (withdrawRes.getStatusInfo().getFamily() != Response.Status.Family.SUCCESSFUL) {
            return Response.status(withdrawRes.getStatusInfo().getStatusCode())
                    .tag("Withdrawal failed.")
                    .build();
        }

        return Response.accepted().build();

    }

    private Response deposit(long toAccount, double amount) {

        logger.info(String.format("Depositing %s from %s", amount, toAccount));

        //TODO pass amount and fromAccount
        Response depositRes = ClientBuilder.newBuilder().build()
                .target(transferProvider.getDepositUrl())
                .request()
                .put(null);
        if (depositRes.getStatusInfo().getFamily() != Response.Status.Family.SUCCESSFUL) {
            return Response.status(depositRes.getStatusInfo().getStatusCode())
                    .tag("Deposit failed.")
                    .build();
        }

        return Response.accepted().build();
    }

    @Compensate
    public Response compensate(URI lraId) {
        logger.log(Level.SEVERE, "LRA id: {0} compensated", lraId);
        return LRAResponse.compensated();
    }

}

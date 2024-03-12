package helidon.cloudbank.transfer;

import java.math.BigDecimal;
import java.net.URI;
import java.time.temporal.ChronoUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.eclipse.microprofile.lra.LRAResponse;
import org.eclipse.microprofile.lra.annotation.Compensate;
import org.eclipse.microprofile.lra.annotation.Complete;
import org.eclipse.microprofile.lra.annotation.ws.rs.LRA;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/transfer")
@ApplicationScoped
public class TransferResource {

    private static final Logger logger = Logger.getLogger(TransferResource.class.getName());

    private final TransferProvider transferProvider;

    private WebTarget withdrawTarget;

    private WebTarget depositTarget;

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
    @LRA(value = LRA.Type.REQUIRES_NEW, timeLimit = 50, timeUnit = ChronoUnit.SECONDS, end = true)
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response createTransfer(@HeaderParam(LRA.LRA_HTTP_CONTEXT_HEADER) URI lraId, TransferOperation operation)
            throws InterruptedException {

        logger.log(Level.INFO, "Started new LRA/transfer Id: {0}", lraId);

        // perform the transfer
        withdraw(operation.from(), operation.amount());
        deposit(operation.to(), operation.amount());

        logger.info(String.format("Transfer of %s from %s to %s succeeded", operation.amount(), operation.from(), operation.to()));
        return Response.ok().build();
    }

    private void withdraw(long fromAccount, BigDecimal amount) {

        logger.info(String.format("Withdrawing %s from %s", amount, fromAccount));

        withdrawTarget = ClientBuilder.newClient().target(transferProvider.getWithdrawUrl());
        logger.info(String.format("Client Builder %s from %s", amount, fromAccount));
        Response withdrawRes = null;
        // try {
            withdrawRes = withdrawTarget
                    .request()
                    .post(Entity.entity(new AccountOperation(fromAccount, amount), MediaType.APPLICATION_JSON_TYPE));
            logger.info(String.format("Withdraw Request Post to Account Service %s from %s", amount, fromAccount));
            if (withdrawRes.getStatusInfo().getFamily() != Response.Status.Family.SUCCESSFUL) {
                throw new WebApplicationException(Response.status(withdrawRes.getStatusInfo().getStatusCode())
                        .tag("Withdrawal failed.")
                        .build());
            }
        // } catch (Exception e) {
        //     // TODO Auto-generated catch block
        //     e.printStackTrace();
        // }
        logger.info(String.format("Withdraw Request Completed : Account %s from %s", amount, fromAccount));
        
    }

    private void deposit(long toAccount, BigDecimal amount) {

        logger.info(String.format("Depositing %s from %s", amount, toAccount));

        depositTarget = ClientBuilder.newClient().target(transferProvider.getDepositUrl());
        // try {
            Response depositRes = depositTarget
                    .request()
                    .post(Entity.entity(new AccountOperation(toAccount, amount), MediaType.APPLICATION_JSON_TYPE));
            if (depositRes.getStatusInfo().getFamily() != Response.Status.Family.SUCCESSFUL) {
                throw new WebApplicationException(Response.status(depositRes.getStatusInfo().getStatusCode())
                        .tag("Deposit failed.")
                        .build());
            }
        // } catch (Exception e) {
        //     // TODO Auto-generated catch block
        //     e.printStackTrace();
        // }
    
    }

    @Compensate
    public Response compensate(URI lraId) {
        logger.log(Level.SEVERE, "LRA id: {0} compensated", lraId);
        return LRAResponse.compensated();
    }
    
    @Complete
    public Response complete(URI lraid) {
        logger.log(Level.INFO, "LRA id: {0} complete", lraid);
        return LRAResponse.completed();
    }

    public record TransferOperation(BigDecimal amount, long from, long to) {

    }

    public record AccountOperation(long account, BigDecimal amount) {

    }
}

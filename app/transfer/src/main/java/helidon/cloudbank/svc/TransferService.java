package helidon.cloudbank.svc;

import java.math.BigDecimal;
import java.net.URI;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.eclipse.microprofile.lra.LRAResponse;
import org.eclipse.microprofile.lra.annotation.Compensate;
import org.eclipse.microprofile.lra.annotation.Complete;

import helidon.cloudbank.config.TransferProvider;
import helidon.cloudbank.transfer.dto.AccountOperation;
import helidon.cloudbank.transfer.dto.TransferOperation;
import helidon.cloudbank.transfer.rest.TransferResource;
import jakarta.inject.Inject;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

public class TransferService {

    private static final Logger logger = Logger.getLogger(TransferResource.class.getName());

    private final TransferProvider transferProvider;

    private WebTarget withdrawTarget;

    private WebTarget depositTarget;

    @Inject
    public TransferService(TransferProvider transferProvider) {
        this.transferProvider = transferProvider;
    }

    public Response startTransfer(URI lraId, TransferOperation operation) {

        logger.log(Level.INFO, "Started new LRA/transfer Id: {0}", lraId);

        // perform the transfer
        withdraw(operation.from(), operation.amount());
        deposit(operation.to(), operation.amount());

        logger.info(String.format("Transfer of %s from %s to %s succeeded", operation.amount(), operation.from(), operation.to()));

        return Response.accepted().build();

    }

    @SuppressWarnings("resource")
    private Response withdraw(long fromAccount, BigDecimal amount) {

        logger.info(String.format("Withdrawing %s from %s", amount, fromAccount));

        withdrawTarget = ClientBuilder.newClient().target(transferProvider.getWithdrawUrl());
        logger.info(String.format("Client Builder %s from %s", amount, fromAccount));
        Response withdrawRes;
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
        logger.info(String.format("Withdraw Request Completed : Account %s from %s", amount, fromAccount));
        return withdrawRes;

    }

    @SuppressWarnings("resource")
    private Response deposit(long toAccount, BigDecimal amount) {

        logger.info(String.format("Depositing %s from %s", amount, toAccount));

        depositTarget = ClientBuilder.newClient().target(transferProvider.getDepositUrl());
        Response depositRes = depositTarget
                .request()
                .post(Entity.entity(new AccountOperation(toAccount, amount), MediaType.APPLICATION_JSON_TYPE));
        if (depositRes.getStatusInfo().getFamily() != Response.Status.Family.SUCCESSFUL) {
            throw new WebApplicationException(Response.status(depositRes.getStatusInfo().getStatusCode())
                    .tag("Deposit failed.")
                    .build());
        }
        return depositRes;
    }

    @Compensate
    public Response compensate(URI lraId) {
        logger.log(Level.SEVERE, "LRA id: {0} compensated", lraId);
        return LRAResponse.compensated();
    }

    @Complete
    public Response complete(URI lraId) {
        logger.log(Level.INFO, "LRA id: {0} complete", lraId);
        return LRAResponse.completed();
    }
}

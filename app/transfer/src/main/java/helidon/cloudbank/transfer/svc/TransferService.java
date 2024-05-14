package helidon.cloudbank.transfer.svc;

import jakarta.inject.Inject;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import jakarta.enterprise.context.ApplicationScoped;

import static java.lang.System.Logger.Level.DEBUG;
import static java.lang.System.Logger.Level.INFO;
import java.math.BigDecimal;
import java.net.URI;

import helidon.cloudbank.transfer.config.TransferProvider;
import helidon.cloudbank.transfer.dto.AccountOperationDto;
import helidon.cloudbank.transfer.dto.TransferOperationDto;

@ApplicationScoped
public class TransferService {

    private static final System.Logger LOG = System.getLogger(TransferService.class.getName());

    private final WebTarget withdrawTarget;

    private final WebTarget depositTarget;

    @Inject
    public TransferService(TransferProvider transferProvider) {
        this.depositTarget =  ClientBuilder.newClient().target(transferProvider.getDepositUrl());
        this.withdrawTarget =  ClientBuilder.newClient().target(transferProvider.getWithdrawUrl());
    }

    public void startTransfer(URI lraId, TransferOperationDto operation) {

        LOG.log(INFO, "Service: start Transfer LRA/transfer Id: {0}", lraId);

        // perform the transfer
        withdraw(operation.fromAccountId(), operation.amount());
        deposit(operation.toAccountId(), operation.amount());

        LOG.log(DEBUG, "Transfer of {0} from {1} to {2} succeeded", operation.amount(),operation.fromAccountId(),operation.toAccountId());
    }

    @SuppressWarnings("resource")
    private void withdraw(long fromAccount, BigDecimal amount) {

        LOG.log(DEBUG, "Withdrawing {0} from {1}", amount, fromAccount);

        Response withdrawRes;

        withdrawRes = withdrawTarget
                .request()
                .post(Entity.entity(new AccountOperationDto(fromAccount, amount), MediaType.APPLICATION_JSON_TYPE));

        if (withdrawRes.getStatusInfo().getFamily() != Response.Status.Family.SUCCESSFUL) {
            throw new WebApplicationException(Response.status(withdrawRes.getStatusInfo().getStatusCode())
                    .tag("TS - Withdrawal failed.")
                    .build());
        }

        LOG.log(DEBUG, "Withdraw Request Completed : Account {0} from {1}", amount, fromAccount);

    }

    @SuppressWarnings("resource")
    private void deposit(long toAccount, BigDecimal amount) {

        LOG.log(DEBUG, "Depositing {0} from {1}", amount, toAccount);

        Response depositRes = depositTarget
                .request()
                .post(Entity.entity(new AccountOperationDto(toAccount, amount), MediaType.APPLICATION_JSON_TYPE));
        if (depositRes.getStatusInfo().getFamily() != Response.Status.Family.SUCCESSFUL) {
            throw new WebApplicationException(Response.status(depositRes.getStatusInfo().getStatusCode())
                    .tag("Deposit failed.")
                    .build());
        }
        LOG.log(DEBUG, "Deposit Request Completed : Account {0} from {1}", amount, toAccount);
    }
    
}

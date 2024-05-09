package helidon.cloudbank.bankfacade.svc;

import jakarta.inject.Inject;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import static java.lang.System.Logger.Level.DEBUG;
import static java.lang.System.Logger.Level.INFO;
import java.util.List;

import helidon.cloudbank.bankfacade.config.BankServiceProvider;
import helidon.cloudbank.bankfacade.dto.AccountDto;
import helidon.cloudbank.bankfacade.dto.TransferOperationDto;

public class BankService {

    private static final System.Logger LOG = System.getLogger(BankService.class.getName());

    private final WebTarget accountTarget;
    private final WebTarget transferTarget;

    @Inject
    public BankService(BankServiceProvider bankSvcProvider) {
        this.accountTarget = ClientBuilder.newClient().target(bankSvcProvider.getAccountUrl());
        this.transferTarget = ClientBuilder.newClient().target(bankSvcProvider.getTransferUrl());
    }

    public boolean validateAccount(long customerId, long accountId) {

        LOG.log(INFO, "Validating if account {0} belongs to customer {1}", accountId, customerId);

        List<AccountDto> accountDTOs = accountTarget
                .path(String.valueOf(customerId))
                .request(MediaType.APPLICATION_JSON_TYPE)
                .get(new GenericType<List<AccountDto>>() {
                });

        for (AccountDto accountdto : accountDTOs) {
            if (accountdto.accountId() == accountId)
                return true;
        }
        return false;
    }

    public Response transfer(TransferOperationDto operation) {

        Response transferRes;

        transferRes = transferTarget
                .request()
                .put(Entity.entity(operation, MediaType.APPLICATION_JSON_TYPE));

        if (transferRes.getStatusInfo().getFamily() != Response.Status.Family.SUCCESSFUL) {
            throw new WebApplicationException(Response.status(transferRes.getStatusInfo().getStatusCode())
                    .tag("Transfer failed.")
                    .build());
        }

        LOG.log(DEBUG, "Transfer of {0} from {1} to {2} succeeded", operation.amount(), operation.fromAccountId(),
                operation.toAccountId());
        return Response.noContent().build();
    }

}

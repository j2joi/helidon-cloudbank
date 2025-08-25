package helidon.cloudbank.agent.svc;

import helidon.cloudbank.agent.config.BankServiceProvider;
import helidon.cloudbank.dto.TransferOperationDto;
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
import java.util.List;


@ApplicationScoped
public class SmartBankingService {
    private final WebTarget facadeCloudBankTarget;
    private static final System.Logger LOG = System.getLogger(SmartBankingService.class.getName());

    @Inject
    public SmartBankingService(BankServiceProvider bankSvcProvider) {
        // this.facadeCloudBankTarget = ClientBuilder.newClient().target(bankSvcProvider.getBankServicesUrl());        
        // this.facadeCloudBankTarget = ClientBuilder.newClient().target("http://cloudbank-bankfacade-module-bankfacade:3000/bank/transfer"); 
        this.facadeCloudBankTarget = ClientBuilder.newClient().target("http://cloudbank.129.80.21.146.nip.io/bank"); 
    }

    @SuppressWarnings("resource")
    public String transfer(TransferOperationDto operation){
        LOG.log(DEBUG, "About to initiate a Tr: "+operation);
        Response transferRes;
        transferRes = facadeCloudBankTarget
                .path("transfer")
                .request()
                .post(Entity.entity(operation, MediaType.APPLICATION_JSON_TYPE));
        LOG.log(INFO, "Transfer Result:  "+transferRes);
        if (transferRes.getStatusInfo().getFamily() != Response.Status.Family.SUCCESSFUL) {
            throw new WebApplicationException(Response.status(transferRes.getStatusInfo().getStatusCode())
                    .tag("Transfer failed.")
                    .build());
        }

        LOG.log(DEBUG, "Transfer of {0} from {1} to {2} succeeded", operation.amount(), operation.fromAccountId(),
                operation.toAccountId());
        // TODO(joi) parse correct Entity
        return transferRes.getEntity().toString();
                
    }

}



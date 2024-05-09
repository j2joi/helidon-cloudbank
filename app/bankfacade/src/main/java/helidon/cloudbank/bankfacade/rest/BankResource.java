package helidon.cloudbank.bankfacade.rest;

import static java.lang.System.Logger.Level.INFO;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.eclipse.microprofile.metrics.annotation.Counted;

import helidon.cloudbank.bankfacade.dto.TransferOperationDto;
import helidon.cloudbank.bankfacade.svc.BankService;

@Path("/bank")
@ApplicationScoped
public class BankResource {

  private static final System.Logger LOG = System.getLogger(BankResource.class.getName());

  private final BankService bankSvc;

  @Inject
  public BankResource(BankService bankSvc) {
    this.bankSvc = bankSvc;
  }

  @POST
  @Path("/transfer")
  @Consumes(MediaType.APPLICATION_JSON)
  @Produces(MediaType.APPLICATION_JSON)
  @Counted(absolute = true, name = "validate_account", description = "validate if an account belongs to a customer")
  public Response transfer(TransferOperationDto operation) {

    LOG.log(INFO, "Validating account and customer id");

    // perform validation
    boolean validated = bankSvc.validateAccount(operation.customerId(),operation.fromAccountId());

    if (validated) {
      // start transfer
      bankSvc.transfer(operation);
    }
    return Response.ok(validated).build();
  }

}

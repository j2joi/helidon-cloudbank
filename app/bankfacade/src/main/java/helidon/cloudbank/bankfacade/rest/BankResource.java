package helidon.cloudbank.bankfacade.rest;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.json.Json;
import jakarta.json.JsonBuilderFactory;
import jakarta.json.JsonObject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.OPTIONS;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import static java.lang.System.Logger.Level.INFO;
import static java.lang.System.Logger.Level.DEBUG;
import java.util.List;

import javax.lang.model.util.Elements.Origin;

import java.util.Collections;

import org.eclipse.microprofile.metrics.annotation.Counted;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponses;

import helidon.cloudbank.bankfacade.svc.BankService;
import helidon.cloudbank.dto.AccountDto;
import helidon.cloudbank.dto.TransferOperationDto;
import io.helidon.microprofile.cors.CrossOrigin;

@Path("/bank")
@RequestScoped
public class BankResource {

  private static final System.Logger LOG = System.getLogger(BankResource.class.getName());
  private static final JsonBuilderFactory JSON = Json.createBuilderFactory(Collections.emptyMap());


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
    boolean validated = bankSvc.validateAccount(operation);

    if (validated) {
      // start transfer
      LOG.log(DEBUG, "Transfer in progress");
      String txAuthCode = bankSvc.transfer(operation);
      // String transferReference = bankSvc.transfer(operation);
      //TODO replace with a correct Tx ID confirmation.
      String transferReference = String.format("TX- %s", operation.transferDate().toString());
      LOG.log(DEBUG, String.format("Transfer approved: %s",transferReference));
      JsonObject entity = JSON.createObjectBuilder()
      .add("Reference", transferReference)
      .add("AuthCode", txAuthCode)
      .build();
      return Response.ok(entity.toString()).build();      
    }
    JsonObject entity = JSON.createObjectBuilder()
      .add("error", "Invalid Request provided")
      .build();
      return Response.status(Response.Status.BAD_REQUEST).entity(entity.toString()).build();    
  }

  @OPTIONS
  @CrossOrigin(
      value = {"http://129.159.126.176:3000/","http://localhost:3000"},
      allowMethods = {"POST","OPTIONS"}
  )
  @Path("/transfer")
  public void optionsForTransfer() {}

  @GET
  @Path("/myaccounts/{customerId}")
  @Produces(MediaType.APPLICATION_JSON)
  @Counted(absolute = true, name = "list_accounts", description = "list customer accounts")  
  @APIResponses({
        // @APIResponse(name = "normal", responseCode = "204", description = "Greeting updated"),
        @APIResponse(name = "missing 'customerId'", responseCode = "400",
                description = "Invalid 'customer Identificator'")})
  public Response accounts(@PathParam("customerId") long customerId) {
    LOG.log(INFO, String.format("Customer id: %d is requesting list of accounts ", customerId));
    if (customerId < 1 && customerId > 1000000 ){
      JsonObject entity = JSON.createObjectBuilder()
      .add("error", "Invalid Request provided")
      .build();
      return Response.status(Response.Status.BAD_REQUEST).entity(entity).build();
    }    
    List<AccountDto> accountData = bankSvc.customerAccounts(customerId);
    if (accountData.isEmpty()){
      LOG.log(DEBUG, String.format("Customer id: %d in request, has no Accounts.", customerId));
      return Response.status(Response.Status.NO_CONTENT).build();
    }
    return Response.ok(accountData).build();
  }

  // CORS requirement
  @OPTIONS
  @CrossOrigin(
      value = {"http://129.159.126.176:3000/","http://localhost:3000"},
      allowMethods = {"GET","OPTIONS"}
  )
  @Path("/myaccounts/{customerId}")
  public void optionsForAccounts() {}

}

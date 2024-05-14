package helidon.cloudbank.account.rest;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.lang.System.Logger;
import java.math.BigDecimal;
import java.net.URI;
import java.util.Optional;

import org.eclipse.microprofile.lra.annotation.AfterLRA;
import org.eclipse.microprofile.lra.annotation.Compensate;
import org.eclipse.microprofile.lra.annotation.Complete;
import org.eclipse.microprofile.lra.annotation.ParticipantStatus;
import org.eclipse.microprofile.lra.annotation.ws.rs.LRA;
import static org.eclipse.microprofile.lra.annotation.ws.rs.LRA.LRA_HTTP_CONTEXT_HEADER;
import static org.eclipse.microprofile.lra.annotation.ws.rs.LRA.LRA_HTTP_ENDED_CONTEXT_HEADER;
import static org.eclipse.microprofile.lra.annotation.ws.rs.LRA.LRA_HTTP_PARENT_CONTEXT_HEADER;
import jakarta.ws.rs.WebApplicationException;

import helidon.cloudbank.account.mapper.AccountMapper;
import helidon.cloudbank.account.mapper.JournalMapper;
import helidon.cloudbank.account.model.Account;
import helidon.cloudbank.account.model.Journal;
import helidon.cloudbank.account.rest.filters.Log;
import helidon.cloudbank.account.svc.AccountService;
import helidon.cloudbank.account.svc.AccountTransferService;
import helidon.cloudbank.account.svc.JournalService;
import helidon.cloudbank.dto.AccountDto;
import helidon.cloudbank.dto.AccountOperationDto;
import helidon.cloudbank.dto.JournalDto;

@Path("/withdraw")
@RequestScoped
// @ApplicationScoped
public class WithdrawResource {

    private static final Logger logger = System.getLogger(WithdrawResource.class.getName());

    // private final AccountService acctsvc;
    // private final JournalService jrnlsvc;
    private final AccountTransferService service;

    @Inject
    // public WithdrawResource(AccountService acctsvc, JournalService jrnlsvc) {
    //     this.acctsvc = acctsvc;
    //     this.jrnlsvc = jrnlsvc;
    // }
    public WithdrawResource(AccountTransferService service){
        this.service = service;
    }
    
    // JAXR error handler .  Configure Exceptions  
    /**
     * Reduce account balance by given amount and write journal entry re the
     * same. Both actions in same local tx
     *
     * @param lraId
     * @param operation
     * @return Response
     */
    @POST
    @LRA(value = LRA.Type.MANDATORY, end = false)
    @Consumes(MediaType.APPLICATION_JSON)
    @Log
    public Response withdraw(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) Optional<URI> lraId, AccountOperationDto operation) {
        // long accountId = operation.account();
        // BigDecimal withdrawAmount = BigDecimal.valueOf(operation.amount());
        try{
            String slraId = lraId.get().toString();
            AccountOperationDto txDetails=new AccountOperationDto(operation.amount(),operation.accountId(),slraId);
            service.withdraw(txDetails).orElseThrow(() -> new WebApplicationException("failed Transaction") );
            // TODO check if just ok as return is lra protocol expected 
            String[] txId = slraId.split("/");
            return Response.ok(String.format("txId: %s",txId[txId.length-1])).build();       
        }catch(Exception e){
            logger.log(Logger.Level.ERROR,
                    String.format("Operation Details %s", operation),e);
            return Response.status(Response.Status.BAD_REQUEST.getStatusCode(),e.getMessage()).build();                
        }        
        
    }

    /**
     * Update LRA state. Do nothing else.
     *
     * @param lraId
     * @return
     * @throws java.lang.Exception
     */
    @PUT
    @Path("/complete")
    @Complete
    @Log
    public Response completeWork(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) String lraId) throws Exception{

        logger.log(Logger.Level.INFO,
                String.format("Withdraw complete called for LRA %s", lraId));

        JournalDto journal = service.getJournalForLRAid(lraId, AccountTransferService.WITHDRAW);
        // Journal jrnl = JournalMapper.INSTANCE.dtoToJournal(journal);
        journal=journal.withLraState(AccountTransferService.getStatusString(ParticipantStatus.Completed));

        service.saveJournal(journal);
        return Response.ok(ParticipantStatus.Completed.name()).build();
    }

    /**
     * Read the journal and increase the balance by the previous withdraw
     * amount. before the LRA
     *
     * @param lraId
     * @return
     * @throws java.lang.Exception
     */
    @PUT
    @Path("/compensate")
    @Compensate
    @Log
    public Response compensateWork(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) Optional<URI> lraId) {
        try{
            logger.log(Logger.Level.INFO,
                    String.format("Account withdraw compensate() called for LRA: %s", lraId.get().toString())
            );
            AccountOperationDto operation = new AccountOperationDto(lraId.get().toString());
            service.compensate(operation);
            return Response.ok(ParticipantStatus.Compensated.name()).build();
        }catch(Exception e){
            logger.log(Logger.Level.ERROR,
            String.format("Failed to compensateWork %s", lraId.get().toString(),e)
            );
            return Response.status(Response.Status.BAD_REQUEST.getStatusCode()).build();
        }        
    }

    @Log
    public Response status(@HeaderParam(LRA_HTTP_CONTEXT_HEADER) String lraId,
            @HeaderParam(LRA_HTTP_PARENT_CONTEXT_HEADER) String parentLRA) throws Exception {
        // JournalDto journal = service.getJournalForLRAid(lraId, AccountTransferService.WITHDRAW);
        // service.status(lraId, AccountTransferService.WITHDRAW);
        return Response.ok(service.status(lraId, AccountTransferService.WITHDRAW)).build();
    }

    /**
     * Delete journal entry for LRA.
     *
     * @param lraId
     * @param status
     * @return
     * @throws java.lang.Exception
     */
    @PUT
    @Path("/after")
    @Consumes("text/plain")
    @AfterLRA
    @Log
    public Response afterLRA(@HeaderParam(LRA_HTTP_ENDED_CONTEXT_HEADER) String lraId,
            String status) throws Exception {
        JournalDto journal = new JournalDto( AccountTransferService.WITHDRAW, lraId, status);                
        service.afterLRA(journal);
        return Response.ok().build();
    }

}

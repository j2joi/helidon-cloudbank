package helidon.cloudbank.account.rest;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;
import jakarta.ws.rs.core.UriInfo;

import java.lang.System.Logger;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import helidon.cloudbank.account.mapper.AccountMapper;
import helidon.cloudbank.account.mapper.JournalMapper;
import helidon.cloudbank.account.model.Journal;
import helidon.cloudbank.account.svc.AccountService;
import helidon.cloudbank.account.svc.JournalService;
import helidon.cloudbank.dto.AccountDto;
import helidon.cloudbank.dto.JournalDto;

@Path("/api/v1")
@RequestScoped
public class AccountResource {

    private final AccountService acctService;
    private final JournalService jrnlService;
    // private final AccountMapper acctMapper;

    private final Logger logger = System.getLogger(AccountResource.class.getName());

    @Inject
    // public AccountResource(AccountService acctService, JournalService
    // jrnlService, AccountMapper acctMapper) {
    public AccountResource(AccountService acctService, JournalService jrnlService) {
        this.acctService = acctService;
        this.jrnlService = jrnlService;
        // this.acctMapper = acctMapper;
    }

    @GET
    @Path("/accounts")
    public List<AccountDto> getAllAccounts() {
        return acctService.findAll();
    }

    // /**
    //  * Create an account.
    //  *
    //  * @param acctDto
    //  * @param uriInfo
    //  * @return Http Status Code
    //  */
    // @POST
    // @Path("/account")
    // @Consumes(MediaType.APPLICATION_JSON)
    // @Produces(MediaType.APPLICATION_JSON)
    // public Response createAccount(AccountDto acctDto, @Context UriInfo uriInfo) {
    //     AccountDto newAccount = acctService.saveAndFlush(acctDto);
    //     logger.log(Logger.Level.INFO, String.format("Create Account %d: ", newAccount.accountId()));
    //     try {

    //         URI location = ClientBuilder
    //                 .newClient()
    //                 .target(uriInfo.getAbsolutePath())
    //                 .path("/{id}")
    //                 .queryParam("id", newAccount.accountId())
    //                 .getUri();
    //         return Response.created(location).build();
    //     } catch (Exception e) {
    //         logger.log(Logger.Level.ERROR,
    //                 String.format("Exception Creating Account: %d", newAccount.accountId()),
    //                 e.getMessage());
    //         return Response.serverError().build();

    //     }
    // }

    /**
     * Create an account.
     *
     * @param acctDto
     * @return Http Status Code
     */
    @POST
    @Path("/account")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response createAccount(AccountDto acctDto) {
        logger.log(Logger.Level.INFO, String.format("Create Account: %s", acctDto));
        try {
            acctService.saveAndFlush(acctDto);
            return Response.ok().build();
        } catch (Exception e) {
            logger.log(Logger.Level.ERROR,
                    String.format("Exception Creating Account: %s", acctDto),
                    e.getMessage());
            return Response.status(Response.Status.BAD_REQUEST).build();
        }
    }
    /**
     * Find an account by Account Id.
     *
     * @param accountId Account Id
     * @return An account
     */
    @GET
    @Path("/account/{accountId}")
    public Response getAccountById(@PathParam("accountId") long accountId) {
        Optional<AccountDto> accountData=Optional.empty();
        try {
            accountData=acctService.findAccountById(accountId);            
            return Response.ok(accountData.get()).build();
        } catch (Exception e) {
            logger.log(Logger.Level.ERROR,
                    String.format("Invoking getAccountById: %d", accountData.get().accountId()),
                    e.getMessage()
            );
            e.printStackTrace();            
            return Response.serverError().build();
        }
    }

    /**
     * Find an account by customer Id.
     *
     * @param customerId Customer Id
     * @return A list opf Account(s)
     */
    @GET
    @Path("/account/getAccounts/{customerId}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getAccountsByCustomerId(@PathParam("customerId") long customerId) {
        try {
            // //TODO auto cast metho param String to long customerId
            // long accCustomerId=Long.parseLong(customerId.trim());
            List<AccountDto> accountData = new ArrayList<>();
            accountData.addAll(acctService.findByAccountCustomerId(customerId));
            if (accountData.isEmpty()) {
                logger.log(Logger.Level.INFO,
                        String.format("Invoking getAccountsByCustomerId: %s and no customer found", customerId));
                return Response.status(Response.Status.NO_CONTENT).build();
            }
            logger.log(Logger.Level.INFO,
                    String.format("Returning all accounts for customerId: %s", customerId)
            );
            return Response.ok(accountData).build();
        } catch (Exception e) {
            logger.log(Logger.Level.ERROR,
                    String.format("Exception encountered retrieving accounts: %s", customerId),
                    e.getMessage()
            );
            e.printStackTrace();            
            return Response.serverError().build();
        }
    }

    /**
     * Delete an Account with specific Id.
     *
     * @param accountId Account ID
     * @return HTTP Status Code
     */
    @DELETE
    @Path("/account/{accountId}")
    public Response deleteAccount(@PathParam("accountId") long accountId) {
        try {
            if (acctService.deleteById(accountId) > 0) {
                logger.log(Logger.Level.INFO,
                        String.format("Invoking deleteAccount: %d", accountId));
                return Response.ok(Status.OK.getStatusCode()).build();
            } else {
                logger.log(Logger.Level.ERROR,
                        String.format("Unable to delete account: %d account doesn't exist", accountId));
                return Response.status(Status.BAD_REQUEST).build();
            }
        } catch (Exception e) {
            logger.log(Logger.Level.ERROR,
                    String.format("Exception encountered deleting account: %d", accountId),
                    e.getMessage());
            return Response.serverError().build();
        }
    }

    /**
     * Get transactions (Journal) for an Account Id.
     *
     * @param accountId Account Id
     * @return List of Journal object(s)
     */
    @GET
    @Path("/account/{accountId}/transactions")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getTransactions(@PathParam("accountId") long accountId) {
        try {
            List<JournalDto> transactions = new ArrayList<>(jrnlService.findJournalByAccountId(accountId));
            if (transactions.isEmpty()) {
                logger.log(Logger.Level.WARNING,
                        String.format("Invoking getTransactions for accountId: %d", accountId));
                return Response.status(Response.Status.NO_CONTENT).build();                
            }
            // return Response.ok(transactions, Response.Status.OK.getReasonPhrase()).build();
            return Response.ok(transactions).build();
        } catch (Exception e) {
            logger.log(Logger.Level.ERROR,
                    String.format("Exception getTransactions for accountId: %d", accountId),e.getMessage());
            e.printStackTrace();
            return Response.noContent().build();
        }
    }

    /**
     * Create a Journal entry.
     *
     * @param journalEntry Journal object
     * @return HTTP Status Code
     */
    @POST
    @Path("/account/journal")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response postSimpleJournalEntry(JournalDto journalEntry) {
        try {
            logger.log(Logger.Level.INFO,
                    String.format("Invoking postSimpleJournalEntry: %s", journalEntry));
            Optional<JournalDto> newJournalEntry = jrnlService.saveAndFlush(journalEntry);
            return Response.ok(newJournalEntry.get()).status(Response.Status.CREATED.getStatusCode(), Response.Status.CREATED.getReasonPhrase()).build();
        } catch (Exception e) {
            logger.log(Logger.Level.ERROR,
                    String.format("Error in postSimpleJournalEntry: %s ", journalEntry));
            // return Response.serverError().build();
            return Response.status(
                    Response.Status.BAD_REQUEST.getStatusCode(),e.getMessage())
                    .build();
        }
    }

    /**
     * Find Journal entries by Account Id.
     *
     * @param accountId Account Id
     * @return Journal object(s)
     */
    @GET
    @Path("/account/{accountId}/journal")
    public List<JournalDto> getJournalEntriesForAccount(@PathParam("accountId") long accountId) {
        return jrnlService.findJournalByAccountId(accountId);
    }

    /**
     * Clears the Journal Entry.
     *
     * @param journalId Journal Id
     * @return HTTP Status Code
     */
    @POST
    @Path("/account/journal/{journalId}/clear")
    public Response clearJournalEntry(@PathParam("journalId") long journalId) {
        try {
            logger.log(Logger.Level.INFO,
                    String.format("Invoking clearJournalEntry - journalId: %d", journalId));
            // Optional<JournalDto> data = jrnlService.findJournalById(journalId);
            // if (data.isPresent()) {
            //     JournalDto newJournalEntry = data.get();
            //     Journal jrnl = JournalMapper.INSTANCE.dtoToJournal(newJournalEntry);
            //     jrnl.setJournalType("DEPOSIT");
            //     jrnlService.saveAndFlush(JournalMapper.INSTANCE.journalToJournalDto(jrnl));
            //     return Response.ok(JournalMapper.INSTANCE.dtoToJournal(newJournalEntry),
            //             Status.OK.getReasonPhrase())
            //             .build();
            // } else {
            //     return Response.accepted(new Journal()).build();
            // }
            JournalDto dto = jrnlService.clearJournalEntry(journalId);
            if (dto.journalId() != 0L){
               return  Response.ok(JournalMapper.INSTANCE.dtoToJournal(dto),
                           Status.OK.getReasonPhrase())
                           .build();    
            }
            return Response.accepted(dto).build();
        } catch (Exception e) {
            logger.log(Logger.Level.INFO,
                    String.format("Error invoking clearJournalEntry - journalId: %d", journalId),
                    e.getMessage());
            // return Response.serverError().build();
            return Response.ok().status(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(),Response.Status.INTERNAL_SERVER_ERROR.getReasonPhrase())
                    .build();
        }
    }

}

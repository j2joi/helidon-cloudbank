package helidon.cloudbank.account.rest;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import helidon.cloudbank.account.mapper.AccountMapper;
import helidon.cloudbank.account.mapper.JournalMapper;
import helidon.cloudbank.account.svc.AccountService;
import helidon.cloudbank.account.model.Journal;
import helidon.cloudbank.account.svc.JournalService;
import helidon.cloudbank.account.model.Account;
import helidon.cloudbank.dto.AccountDto;
import helidon.cloudbank.dto.JournalDto;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;
import jakarta.ws.rs.core.UriInfo;
import java.lang.System.Logger;

@Path("/api/v1")
@RequestScoped
public class AccountResource {

    private final AccountService acctService;
    private final JournalService jrnlService;
    private final AccountMapper acctMapper;

    private final Logger logger = System.getLogger(AccountResource.class.getName());

    @Inject
    public AccountResource(AccountService acctService, JournalService jrnlService, AccountMapper acctMapper) {

        this.acctService = acctService;
        this.jrnlService = jrnlService;
        this.acctMapper = acctMapper;
    }

    @GET
    @Path("/accounts")
    public List<AccountDto> getAllAccounts() {
        return acctService.findAll();
    }

    /**
     * Create an account.
     *
     * @param AccountDto object
     * @param uriInfo
     * @return Http Status Code
     */
    @POST
    @Path("/account")
    public Response createAccount(AccountDto acctDto, @Context UriInfo uriInfo) {
        AccountDto newAccount = acctService.saveAndFlush(acctDto);
        logger.log(Logger.Level.INFO, String.format("Create Account %d: ", newAccount.accountId()));
        try {

            URI location = ClientBuilder
                    .newClient()
                    .target(uriInfo.getAbsolutePath())
                    .path("/{id}")
                    .queryParam("id", newAccount.accountId())
                    .getUri();
            return Response.created(location).build();
        } catch (Exception e) {
            logger.log(Logger.Level.ERROR,
                    String.format("Exception Creating Account: %d", newAccount.accountId()),
                    e.getMessage()
            );
            return Response.ok(
                    newAccount,
                    Status.INTERNAL_SERVER_ERROR.getReasonPhrase())
                    .build();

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
        Optional<AccountDto> accountData = acctService.findAccountById(accountId);
        try {
            logger.log(Logger.Level.INFO,
                    String.format("Invoking getAccountById: %d", accountData.get().accountId())
                    );
            return accountData.map(account -> Response.ok(
                    AccountMapper.INSTANCE.toAccount(account),
                    Response.Status.OK.getReasonPhrase())
                    .build())
                    .orElseGet(() -> Response.ok()
                    .status(Response.Status.NOT_FOUND)
                    .build());
        } catch (Exception e) {
            logger.log(Logger.Level.ERROR,
                    String.format("Invoking getAccountById: %d", accountData.get().accountId()),
                    e.getMessage()
            );
            return Response.ok(
                    null,
                    Status.INTERNAL_SERVER_ERROR.getReasonPhrase())
                    .build();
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
    public Response getAccountsByCustomerId(@PathParam("customerId") String customerId) {
        try {
            List<AccountDto> accountData = new ArrayList<>();
            accountData.addAll(acctService.findByAccountCustomerId(customerId));
            if (accountData.isEmpty()) {
                logger.log(Logger.Level.INFO,
                        String.format("Invoking getAccountsByCustomerId: %s and no customer found", customerId)
                );
                return Response.status(Response.Status.NO_CONTENT).build();
            }
            logger.log(Logger.Level.INFO,
                    String.format("Returning all accounts for customerId: %s", customerId)
            );
            return Response.ok(accountData,
                    Status.OK.getReasonPhrase())
                    .build();
        } catch (Exception e) {
            logger.log(Logger.Level.ERROR,
                    String.format("Exception encountered retrieving accounts: %s", customerId),
                    e.getMessage()
            );
            return Response.ok(
                    null,
                    Status.INTERNAL_SERVER_ERROR.getReasonPhrase())
                    .build();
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
                        String.format("Invoking deleteAccount: %d", accountId)
                );
                return Response.ok(Status.OK.getStatusCode()).build();
            } else {
                logger.log(Logger.Level.ERROR,
                        String.format("Unable to delete account: %d account doesn't exist", accountId));
                return Response.ok(Status.BAD_REQUEST.getStatusCode()).build();
            }
        } catch (Exception e) {
            logger.log(Logger.Level.ERROR,
                    String.format("Exception encountered deleting account: %d", accountId),
                    e.getMessage()
            );
            return Response.status(Status.INTERNAL_SERVER_ERROR).build();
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
    public Response getTransactions(@PathParam("accountId") long accountId) {
        try {
            List<JournalDto> transactions = new ArrayList<>(jrnlService.findJournalByAccountId(accountId));
            if (transactions.isEmpty()) {
                logger.log(Logger.Level.WARNING,
                        String.format("Invoking getTransactions for accountId: %d", accountId)
                );
                return Response.status(Response.Status.NO_CONTENT).build();
            }
            return Response.ok(transactions, Response.Status.OK.getReasonPhrase()).build();
        } catch (Exception e) {
            logger.log(Logger.Level.ERROR,
                    String.format("Exception getTransactions for accountId: %d", accountId)
            );
            return Response.ok(null,
                    Status.INTERNAL_SERVER_ERROR.getReasonPhrase())
                    .build();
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
    public Response postSimpleJournalEntry(JournalDto journalEntry) {
        try {
            logger.log(Logger.Level.INFO,
                    String.format("Invoking postSimpleJournalEntry: %d", journalEntry.journalId())
            );
            JournalDto newJournalEntry = jrnlService.saveAndFlush(journalEntry);
            return Response.ok(newJournalEntry, Response.Status.CREATED.getReasonPhrase()).build();
        } catch (Exception e) {
            logger.log(Logger.Level.ERROR,
                    String.format("Error in postSimpleJournalEntry: %d", journalEntry.journalId())
            );
            return Response.ok(null,
                    Status.INTERNAL_SERVER_ERROR.getReasonPhrase())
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
                    String.format("Invoking clearJournalEntry journalId: %d", journalId)
            );
            Optional<JournalDto> data = jrnlService.findJournalById(journalId);
            if (data.isPresent()) {
                Journal journal = JournalMapper.INSTANCE.dtoToJournal(data.get());
                journal.setJournalType(Journal.DEPOSIT);
                JournalDto newJournalEntry = JournalMapper.INSTANCE.journalToJournalDto(journal);
                jrnlService.saveAndFlush(newJournalEntry);
                return Response.ok(newJournalEntry,
                        Status.OK.getReasonPhrase())
                        .build();
            } else {
                return Response.accepted(new Journal())
                        .build();
            }
        } catch (Exception e) {
            logger.log(Logger.Level.ERROR,
                    String.format("Error invoking clearJournalEntry journalId: %d", journalId),
                    e.getMessage()
            );
            return Response.ok(null,
                    Status.INTERNAL_SERVER_ERROR.getReasonPhrase())
                    .build();
        }
    }

}

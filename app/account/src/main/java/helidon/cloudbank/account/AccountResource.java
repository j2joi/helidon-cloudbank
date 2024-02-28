package helidon.cloudbank.account;

import helidon.cloudbank.journal.Journal;
import helidon.cloudbank.journal.JournalService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;
import jakarta.ws.rs.core.UriInfo;


import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Path("/api/v1")
@RequestScoped
public class AccountResource {

    private final AccountService acctService;
    private final JournalService jrnlService;

    @Inject
    public AccountResource(AccountService acctService, JournalService jrnlService) {

        this.acctService = acctService;
        this.jrnlService = jrnlService;
    }

    @GET
    @Path("/accounts")
    public List<Account> getAllAccounts()  {
        return acctService.findAll();
    }

    /**
     * Create an account.
     * @param account Account object
     * @return Http Status Code
     */
    @POST
    @Path("/account")
    public Response createAccount(Account account, @Context UriInfo uriInfo) {
        try {
            Account newAccount = acctService.saveAndFlush(account);

            URI location = ClientBuilder
                    .newClient()
                    .target(uriInfo.getAbsolutePath())
                    .path("/{id}")
                    .queryParam("id", newAccount.getAccountId())
                    .getUri();
            return Response.created(location).build();
        } catch (Exception e) {
            return Response.ok(
                    account,
                    Status.INTERNAL_SERVER_ERROR.getReasonPhrase())
                    .build();

        }
    }

    /**
     * Find an account by Account Id.
     * @param accountId Account Id
     * @return An account
     */
    @GET
    @Path("/account/{accountId}")
    public Response getAccountById(@PathParam("accountId") long accountId) {
        Optional<Account> accountData = acctService.findByAccountId(accountId);
        try {
            return accountData.map(account -> Response.ok(
                                                account,
                                                Response.Status.OK.getReasonPhrase())
                                                .build())
                    .orElseGet(() -> Response.ok()
                                        .status(Response.Status.NOT_FOUND)
                                        .build());
        } catch (Exception e) {
            return Response.ok(
                    null,
                    Status.INTERNAL_SERVER_ERROR.getReasonPhrase())
                    .build();
        }
    }

    /**
     * Find an account by customer Id.
     * @param customerId Customer Id
     * @return A list opf Account(s)
     */
    @GET
    @Path("/account/getAccounts/{customerId}")
    public Response getAccountsByCustomerId(@PathParam("customerId") String customerId) {
        try {
            List<Account> accountData = new ArrayList<Account>();
            accountData.addAll(acctService.findByAccountCustomerId(customerId));
            if (accountData.isEmpty()) {
                return Response.status(Response.Status.NO_CONTENT).build();
            }
            return Response.ok(accountData,
                            Status.OK.getReasonPhrase())
                            .build();
        } catch (Exception e) {
            return Response.ok (
                    null,
                    Status.INTERNAL_SERVER_ERROR.getReasonPhrase())
                    .build();
        }
    }

    /**
     * Delete an Account with specific Id.
     * @param accountId Account ID
     * @return HTTP Status Code
     */
    @DELETE
    @Path("/account/{accountId}")
    public Response deleteAccount(@PathParam("accountId") long accountId) {
        try {
            if (acctService.deleteById(accountId) > 0) {
                return Response.ok(Status.OK.getStatusCode()).build();
            } else {
                return Response.ok(Status.BAD_REQUEST.getStatusCode()).build();
            }
        } catch (Exception e) {
            return Response.status(Status.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Get transactions (Journal) for an Account Id.
     * @param accountId Account Id
     * @return List of Journal object(s)
     */
    @GET
    @Path("/account/{accountId}/transactions")
    public Response getTransactions(@PathParam("accountId") long accountId) {
        try {
            List<Journal> transactions = new ArrayList<Journal>();
            transactions.addAll(jrnlService.findByAccountId(accountId));
            if (transactions.isEmpty()) {
                return Response.status(Response.Status.NO_CONTENT).build();
            }
            return Response.ok(transactions, Response.Status.OK.getReasonPhrase()).build();
        } catch (Exception e) {
            return Response.ok(null,
                    Status.INTERNAL_SERVER_ERROR.getReasonPhrase())
                    .build();
        }
    }

    /**
     * Create a Journal entry.
     * @param journalEntry Journal object
     * @return HTTP Status Code
     */
    @POST
    @Path("/account/journal")
    public Response postSimpleJournalEntry(Journal journalEntry) {
        try {
            Journal newJournalEntry = jrnlService.saveAndFlush(journalEntry);
            return Response.ok(newJournalEntry, Response.Status.CREATED.getReasonPhrase()).build();
        } catch (Exception e) {
            return Response.ok(null,
                    Status.INTERNAL_SERVER_ERROR.getReasonPhrase())
                    .build();
        }
    }

    /**
     * Find Journal entries by Account Id.
     * @param accountId Account Id
     * @return Journal object(s)
     */
    @GET
    @Path("/account/{accountId}/journal")
    public List<Journal> getJournalEntriesForAccount(@PathParam("accountId") long accountId) {
        return jrnlService.findJournalByAccountId(accountId);
    }

    /**
     * Clears the Journal Entry.
     * @param journalId Journal Id
     * @return HTTP Status Code
     */
    @POST
    @Path("/account/journal/{journalId}/clear")
    public Response clearJournalEntry(@PathParam("journalId") long journalId) {
        try {
            Optional<Journal> data = jrnlService.findById(journalId);
            if (data.isPresent()) {
                Journal newJournalEntry = data.get();
                newJournalEntry.setJournalType(Journal.DEPOSIT);
                jrnlService.saveAndFlush(newJournalEntry);
                return Response.ok(newJournalEntry,
                        Status.OK.getReasonPhrase())
                        .build();
            } else {
                return Response.accepted(new Journal())
                        .build();
            }
        } catch (Exception e) {
            return Response.ok(null,
                    Status.INTERNAL_SERVER_ERROR.getReasonPhrase())
                    .build();
        }
    }

}

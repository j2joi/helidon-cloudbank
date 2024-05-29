// Copyright (c) 2024, Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/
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
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;

import java.lang.System.Logger;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.eclipse.microprofile.metrics.annotation.Counted;

import helidon.cloudbank.account.mapper.JournalMapper;
import helidon.cloudbank.account.svc.AccountService;
import helidon.cloudbank.account.svc.JournalService;
import helidon.cloudbank.dto.AccountDto;
import helidon.cloudbank.dto.JournalDto;

@Path("/api/v1")
@RequestScoped
@Counted(name = "total_accounts", description="Displays aggregated metrics for Account API")
public class AccountResource {

    private final AccountService acctService;
    private final JournalService jrnlService;

    private final Logger logger = System.getLogger(AccountResource.class.getName());

    @Inject
    public AccountResource(AccountService acctService, JournalService jrnlService) {
        this.acctService = acctService;
        this.jrnlService = jrnlService;
    }

    @GET
    @Path("/accounts")
    @Counted(absolute = true, name="get_all_accounts", description="Displays the number of times all accounts have been retrieved")    
    public List<AccountDto> getAllAccounts() {
        return acctService.findAll();
    }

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
    @Counted(absolute = true, name="create_account", description="Displays the number of times the account API has been invoked to create a new account")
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
    @Counted(absolute = true, name="get_account_by_id", description="Displays the number of times 1 account has been retrieved by ID")
    public Response getAccountById(@PathParam("accountId") long accountId) {
        Optional<AccountDto> accountData = Optional.empty();
        try {
            accountData = acctService.findAccountById(accountId);
            return Response.ok(accountData.get()).build();
        } catch (Exception e) {
            logger.log(Logger.Level.ERROR,
                    String.format("Invoking getAccountById: %d", accountData.get().accountId()),
                    e.getMessage());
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
    @Counted(absolute = true, name="get_customer_account_by_id", description="Displays the number of times a customer's account has been retrieved by ID")    
    @Produces(MediaType.APPLICATION_JSON)
    public Response getAccountsByCustomerId(@PathParam("customerId") long customerId) {
        try {
            List<AccountDto> accountData = new ArrayList<>();
            accountData.addAll(acctService.findByAccountCustomerId(customerId));
            if (accountData.isEmpty()) {
                logger.log(Logger.Level.INFO,
                        String.format("Invoking getAccountsByCustomerId: %s and no customer found", customerId));
                return Response.status(Response.Status.NO_CONTENT).build();
            }
            logger.log(Logger.Level.INFO,
                    String.format("Returning all accounts for customerId: %s", customerId));
            return Response.ok(accountData).build();
        } catch (Exception e) {
            logger.log(Logger.Level.ERROR,
                    String.format("Exception encountered retrieving accounts: %s", customerId),
                    e.getMessage());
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
    @Counted(absolute = true,  name="delete_account", description="Displays the number of times the function to delete an account has been invoked.")    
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
            return Response.ok(transactions).build();
        } catch (Exception e) {
            logger.log(Logger.Level.ERROR,
                    String.format("Exception getTransactions for accountId: %d", accountId), e.getMessage());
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
            return Response.ok(newJournalEntry.get())
                    .status(Response.Status.CREATED.getStatusCode(), Response.Status.CREATED.getReasonPhrase()).build();
        } catch (Exception e) {
            logger.log(Logger.Level.ERROR,
                    String.format("Error in postSimpleJournalEntry: %s ", journalEntry));
            return Response.status(
                    Response.Status.BAD_REQUEST.getStatusCode(), e.getMessage())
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
            JournalDto dto = jrnlService.clearJournalEntry(journalId);
            if (dto.journalId() != 0L) {
                return Response.ok(JournalMapper.INSTANCE.dtoToJournal(dto),
                        Status.OK.getReasonPhrase())
                        .build();
            }
            return Response.accepted(dto).build();
        } catch (Exception e) {
            logger.log(Logger.Level.INFO,
                    String.format("Error invoking clearJournalEntry - journalId: %d", journalId),
                    e.getMessage());
            return Response.ok()
                    .status(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(),
                            Response.Status.INTERNAL_SERVER_ERROR.getReasonPhrase())
                    .build();
        }
    }

}

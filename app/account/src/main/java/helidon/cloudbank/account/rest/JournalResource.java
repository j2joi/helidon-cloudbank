// Copyright (c) 2024 Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl.

package helidon.cloudbank.account.rest;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;

import java.lang.System.Logger;
import java.util.List;
import java.util.Optional;

import helidon.cloudbank.account.mapper.JournalMapper;
import helidon.cloudbank.account.svc.JournalService;
import helidon.cloudbank.dto.JournalDto;

public class JournalResource {

    private final JournalService jrnlService;
    private final Logger logger = System.getLogger(JournalResource.class.getName());

    @Inject
    public JournalResource(JournalService jrnlService) {
        this.jrnlService = jrnlService;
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
    public Response postSimpleJournalEntry(JournalDto journalEntry) {
        try {
            Optional<JournalDto> newJournalEntry = jrnlService.saveAndFlush(journalEntry);
            return Response.ok(newJournalEntry.get(),
                    Status.CREATED.getReasonPhrase())
                    .build();
        } catch (Exception e) {
            logger.log(Logger.Level.ERROR,
                    String.format("Exception: Invoking postSimpleJournalEntry - journalId: %s", journalEntry), e);
            return Response.status(Response.Status.BAD_REQUEST.getStatusCode(),
                    e.getMessage())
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

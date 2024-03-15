package helidon.cloudbank.journal;

import java.util.List;
import java.util.Optional;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;

public class JournalResource {

    private final JournalService jrnlService;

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
    public Response postSimpleJournalEntry(Journal journalEntry) {
        try {
            Journal newJournalEntry = jrnlService.saveAndFlush(journalEntry);
            return Response.ok(newJournalEntry,
                    Status.CREATED.getReasonPhrase())
                    .build();
        } catch (Exception e) {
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
    public List<Journal> getJournalEntriesForAccount(@PathParam("accountId") long accountId) {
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
            Optional<Journal> data = jrnlService.findById(journalId);
            if (data.isPresent()) {
                Journal newJournalEntry = data.get();
                newJournalEntry.setJournalType("DEPOSIT");
                jrnlService.saveAndFlush(newJournalEntry);
                return Response.ok(newJournalEntry,
                        Status.OK.getReasonPhrase())
                        .build();
            } else {
                return Response.accepted(new Journal()).build();
            }
        } catch (Exception e) {
            return Response.ok(null,
                    Status.INTERNAL_SERVER_ERROR.getReasonPhrase())
                    .build();
        }
    }
}

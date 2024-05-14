package helidon.cloudbank.account.rest;

import java.util.List;
import java.util.Optional;

import helidon.cloudbank.account.mapper.JournalMapper;
import helidon.cloudbank.account.svc.JournalService;
import helidon.cloudbank.account.model.Journal;
import helidon.cloudbank.dto.JournalDto;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;
import java.lang.System.Logger;

import static helidon.cloudbank.account.mapper.JournalMapper.INSTANCE;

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
    // @Produces(MediaType.APPLICATION_JSON)
    public Response postSimpleJournalEntry(JournalDto journalEntry) {
        // try {
        //     logger.log(Logger.Level.INFO,
        //             String.format("Invoking postSimpleJournalEntry - journalId: %d", journalEntry.journalId()));
        //     JournalDto newJournalEntry = jrnlService.saveAndFlush(journalEntry);
        //     Journal jrnl = JournalMapper.INSTANCE.dtoToJournal(newJournalEntry);
        //     return Response.ok(jrnl,
        //             Status.CREATED.getReasonPhrase())
        //             .build();
        // } catch (Exception e) {
        //     logger.log(Logger.Level.ERROR,
        //             String.format("Invoking postSimpleJournalEntry - journalId: %d", journalEntry.journalId()),
        //             e.getMessage());
        //     return Response.serverError().build();
        // }
        try {
            Optional<JournalDto> newJournalEntry = jrnlService.saveAndFlush(journalEntry);
            return Response.ok(newJournalEntry.get(),
                    Status.CREATED.getReasonPhrase())
                    .build();
        } catch (Exception e) {
            logger.log(Logger.Level.ERROR,
                    String.format("Exception: Invoking postSimpleJournalEntry - journalId: %s", journalEntry),e);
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

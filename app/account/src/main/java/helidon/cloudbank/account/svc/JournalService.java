package helidon.cloudbank.account.svc;

import java.lang.System.Logger;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import helidon.cloudbank.account.mapper.JournalMapper;
import helidon.cloudbank.dto.JournalDto;
import io.helidon.builder.api.Option;
import helidon.cloudbank.account.model.Journal;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;

import org.eclipse.microprofile.lra.annotation.ParticipantStatus;

@ApplicationScoped
public class JournalService {

        @PersistenceContext(unitName = "journal")
        private EntityManager entityManager;

        private static final Logger logger = System.getLogger(JournalService.class.getName());                
        // @Inject
        // public JournalService() {

        // }

        @Transactional(Transactional.TxType.REQUIRED)
        public void save(JournalDto journalDto) {
                // entityManager.persist(
                //                 JournalMapper.INSTANCE.dtoToJournal(journalDto));
                entityManager.merge(JournalMapper.INSTANCE.dtoToJournal(journalDto));
        }

        // @SuppressWarnings("resource")
        // public JournalDto getJournalForLRAid(String lraId, String journalType) {
        //         Optional<JournalDto> journal = findJournalByLraIdAndJournalType(lraId, journalType);
        //         if (journal.isEmpty()) {
        //                 // TODO confirm that this save Journal is correct
        //                 new Jo
        //                 save(new JournalDto(-1, BigDecimal.ZERO, lraId,,"unknown",
        //                                 getStatusString(ParticipantStatus.FailedToComplete)));
        //                 // throw new Exception("Journal entry does not exist for lraId:" + lraId);
        //                 throw new WebApplicationException(Response.status(Status.BAD_REQUEST)
        //                                 .tag("Journal: Withdrawal failed.")
        //                                 .build());
        //         }
        //         return journal.get();
        // }

        // public ParticipantStatus status(String lraId, String journalType) {
        //         JournalDto journal = getJournalForLRAid(lraId, journalType);
        //         if (getStatusFromString(journal.lraState()).equals(ParticipantStatus.Compensated)) {
        //                 return ParticipantStatus.Compensated;
        //         } else {
        //                 return ParticipantStatus.Completed;
        //         }
        // }

        // /**
        //  * Update the LRA status in the journal table during the "after LRA" phase.
        //  *
        //  * @param lraId       LRA Id
        //  * @param status      Status
        //  * @param journalType Journal Type
        //  * @throws Exception Exception
        //  */
        // public void afterLRA(String lraId, String status, String journalType) {
        //         JournalDto journal = getJournalForLRAid(lraId, journalType);
        //         Journal jrnl = JournalMapper.INSTANCE.dtoToJournal(journal);
        //         jrnl.setLraState(status);
        //         save(JournalMapper.INSTANCE.journalToJournalDto(jrnl));
        // }

        // /**
        //  * Get status od LRA participant.
        //  *
        //  * @param status Status code
        //  * @return Returns status code
        //  */
        // public static String getStatusString(ParticipantStatus status) {
        //         return switch (status) {
        //                 case Compensated ->
        //                         "Compensated";
        //                 case Completed ->
        //                         "Completed";
        //                 case FailedToCompensate ->
        //                         "Failed to Compensate";
        //                 case FailedToComplete ->
        //                         "Failed to Complete";
        //                 case Active ->
        //                         "Active";
        //                 case Compensating ->
        //                         "Compensating";
        //                 case Completing ->
        //                         "Completing";
        //                 default ->
        //                         "Unknown";
        //         };
        // }

        // /**
        //  * Get LRA Status from a string.
        //  *
        //  * @param statusString Status
        //  * @return Participant Status
        //  */
        // public static ParticipantStatus getStatusFromString(String statusString) {
        //         return switch (statusString) {
        //                 case "Compensated" ->
        //                         ParticipantStatus.Compensated;
        //                 case "Completed" ->
        //                         ParticipantStatus.Completed;
        //                 case "Failed to Compensate" ->
        //                         ParticipantStatus.FailedToCompensate;
        //                 case "Failed to Complete" ->
        //                         ParticipantStatus.FailedToComplete;
        //                 case "Active" ->
        //                         ParticipantStatus.Active;
        //                 case "Compensating" ->
        //                         ParticipantStatus.Compensating;
        //                 case "Completing" ->
        //                         ParticipantStatus.Completing;
        //                 default ->
        //                         null;
        //         };
        // }

        // @Transactional(Transactional.TxType.REQUIRED)
        // public JournalDto saveAndFlush(JournalDto journalDto) {
        //         entityManager.persist(JournalMapper.INSTANCE.dtoToJournal(journalDto));
        //         return journalDto;
        // }

        @Transactional(Transactional.TxType.REQUIRED)
        public Optional<JournalDto> saveAndFlush(JournalDto journalDto) {
                try{
                logger.log(Logger.Level.INFO,
                        String.format("Journal to be Flushed: %s", journalDto));
                entityManager.persist(JournalMapper.INSTANCE.dtoToJournal(journalDto));
                logger.log(Logger.Level.DEBUG,String.format("Saving Operation Journal %s.", journalDto));
                // return journalDto;
                return Optional.of(journalDto);
                }catch(EntityExistsException eeException){
                     return Optional.empty();   
                }
        }

        public List<JournalDto> findJournalByAccountId(long accountId) {
                // TypedQuery<Journal> query = entityManager.createNamedQuery("findAcctById",
                // Journal.class);
                // TypedQuery<Journal> query = entityManager.createNamedQuery("findByAccountId", Journal.class);
                // List<Journal> journals = query.setParameter("accountId", accountId).getResultList();
                // return JournalMapper.INSTANCE.toJournalDtos(journals);
                TypedQuery<Journal> query = entityManager.createNamedQuery("findByAccountId", Journal.class);
                List<Journal> journals = query.setParameter("accountId", accountId).getResultList();
                return JournalMapper.INSTANCE.toJournalDtos(journals);
        }

        public Optional<JournalDto> findJournalById(long journalId) {
                try {
                        TypedQuery<Journal> query = entityManager.createNamedQuery("findJournalById", Journal.class);
                        Journal jrnl = query.setParameter("journalId", journalId).getSingleResult();
                        JournalDto response = JournalMapper.INSTANCE.journalToJournalDto(jrnl);
                        return Optional.ofNullable(response);
                } catch (NoResultException nre) {
                        return Optional.empty();
                }
        }

        public Optional<JournalDto> findJournalByLraIdAndJournalType(String lraId, String journalType) {
                try {
                        TypedQuery<Journal> query = entityManager.createNamedQuery("findJournalByLraIdAndJournalType",
                                        Journal.class);
                        query.setParameter("lraId", lraId);
                        query.setParameter("journalType", journalType);
                        JournalDto response = JournalMapper.INSTANCE.journalToJournalDto(query.getSingleResult());
                        return Optional.ofNullable(response);
                } catch (NoResultException nre) {
                        return Optional.empty();
                }
        }

        // protected Journal findJournalByLraIdAndJournalType(String lraId, String journalType) {
        //         try {
        //                 TypedQuery<Journal> query = entityManager.createNamedQuery("findJournalByLraIdAndJournalType",
        //                                 Journal.class);
        //                 query.setParameter("lraId", lraId);
        //                 query.setParameter("journalType", journalType);
        //                 JournalDto response = JournalMapper.INSTANCE.journalToJournalDto(query.getSingleResult());
        //                 return Optional.ofNullable(response);
        //         } catch (NoResultException nre) {
        //                 return Optional.ofNullable(null);
        //         }
        // }

        @Transactional(Transactional.TxType.REQUIRED)
        private Journal saveAndFlush(Journal journal) {
                entityManager.persist(journal);
                // return journalDto;
                return null;//TO DO
        }
        
        @Transactional(Transactional.TxType.REQUIRED)
        public void save(Journal journal) {
                entityManager.merge(journal);
        }

        public JournalDto clearJournalEntry(long journalId){
                // Optional<JournalDto> data = findJournalById(journalId);
                try{
                        TypedQuery<Journal> query = entityManager.createNamedQuery("findJournalById", Journal.class);
                        Journal jrnl = query.setParameter("journalId", journalId).getSingleResult();
                        // JournalDto response = JournalMapper.INSTANCE.journalToJournalDto(jrnl);
                        jrnl.setJournalType("DEPOSIT");
                        saveAndFlush(jrnl);
                return JournalMapper.INSTANCE.journalToJournalDto(jrnl);
                }catch(NoResultException nre){
                        return JournalMapper.INSTANCE.journalToJournalDto(new Journal()); 
                }
                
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
        }
}

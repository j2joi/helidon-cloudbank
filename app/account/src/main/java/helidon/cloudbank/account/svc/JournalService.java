// Copyright (c) 2024 Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl.

package helidon.cloudbank.account.svc;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;

import java.lang.System.Logger;
import java.util.List;
import java.util.Optional;

import helidon.cloudbank.account.mapper.JournalMapper;
import helidon.cloudbank.account.model.Journal;
import helidon.cloudbank.dto.JournalDto;

@ApplicationScoped
public class JournalService {

        @PersistenceContext(unitName = "journal")
        private EntityManager entityManager;

        private static final Logger logger = System.getLogger(JournalService.class.getName());

        @Transactional(Transactional.TxType.REQUIRED)
        public void save(JournalDto journalDto) {
                entityManager.merge(JournalMapper.INSTANCE.dtoToJournal(journalDto));
        }

        @Transactional(Transactional.TxType.REQUIRED)
        public Optional<JournalDto> saveAndFlush(JournalDto journalDto) {
                try {
                        logger.log(Logger.Level.INFO,
                                        String.format("Journal to be Flushed: %s", journalDto));
                        entityManager.persist(JournalMapper.INSTANCE.dtoToJournal(journalDto));
                        logger.log(Logger.Level.DEBUG, String.format("Saving Operation Journal %s.", journalDto));
                        return Optional.of(journalDto);
                } catch (EntityExistsException eeException) {
                        return Optional.empty();
                }
        }

        public List<JournalDto> findJournalByAccountId(long accountId) {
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

        @Transactional(Transactional.TxType.REQUIRED)
        private Journal saveAndFlush(Journal journal) {
                entityManager.persist(journal);

                return null;// TO DO
        }

        @Transactional(Transactional.TxType.REQUIRED)
        public void save(Journal journal) {
                entityManager.merge(journal);
        }

        public JournalDto clearJournalEntry(long journalId) {
                try {
                        TypedQuery<Journal> query = entityManager.createNamedQuery("findJournalById", Journal.class);
                        Journal jrnl = query.setParameter("journalId", journalId).getSingleResult();
                        jrnl.setJournalType("DEPOSIT");
                        saveAndFlush(jrnl);
                        return JournalMapper.INSTANCE.journalToJournalDto(jrnl);
                } catch (NoResultException nre) {
                        return JournalMapper.INSTANCE.journalToJournalDto(new Journal());
                }
        }
}

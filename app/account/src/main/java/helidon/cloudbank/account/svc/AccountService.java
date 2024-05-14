// Copyright (c) 2024 Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl.

package helidon.cloudbank.account.svc;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;

import java.lang.System.Logger;
import java.util.List;
import java.util.Optional;

import helidon.cloudbank.account.mapper.AccountMapper;
import helidon.cloudbank.account.model.Account;
import helidon.cloudbank.dto.AccountDto;
import helidon.cloudbank.dto.AccountOperationDto;
import helidon.cloudbank.dto.JournalDto;

@ApplicationScoped
public class AccountService {

    private static final Logger logger = System.getLogger(AccountService.class.getName());
    
    @PersistenceContext(unitName = "account")
    private EntityManager entityManager;

    @Inject
    public AccountService() {

    }

    public AccountDto createNewAccount(AccountDto acctDto) {
        Account account = AccountMapper.INSTANCE.toAccount(acctDto);
        account.setAccountOpenedDate(new java.sql.Date((new java.util.Date()).getTime()));
        entityManager.persist(account);
        entityManager.flush();
        logger.log(Logger.Level.INFO,
            String.format("New Account persisted: %s",acctDto)
        );
        acctDto=AccountMapper.INSTANCE.toAccountDto(account);
        return acctDto;

    }

    @Transactional(Transactional.TxType.REQUIRED)
    public AccountDto saveAndFlush(AccountDto acctDto) {
        entityManager.persist(AccountMapper.INSTANCE.toAccount(acctDto));
        entityManager.flush();
        logger.log(Logger.Level.INFO,
            String.format("New Account persisted: %s",acctDto)
        );
        return acctDto;

    }

    public Optional<AccountDto> getAccountForJournal(JournalDto journal) {
        return findAccountById(journal.accountId());         
    }

    public Optional<AccountDto> getAccountById(AccountOperationDto dto) {        
            return findAccountById(dto.accountId());            
    }
    
    @Transactional(Transactional.TxType.REQUIRED)
    public void saveAccount(AccountDto account) {
        Account toMerge = AccountMapper.INSTANCE.toAccount(account);
        logger.log(Logger.Level.DEBUG,String.format("savingAccount: %s",toMerge));
        save(toMerge);
    }



    public List<AccountDto> findAll() {
        TypedQuery<Account> query = entityManager.createNamedQuery("getAccounts", Account.class);
        List<AccountDto> accounts = AccountMapper.INSTANCE.toAccountDtos(query.getResultList());
        return accounts;

    }

    public Optional<AccountDto> findAccountById(long accountId) {
        try {
            TypedQuery<Account> query = entityManager.createNamedQuery("findAcctById", Account.class);
            Account acct = query.setParameter("accountId", accountId).getSingleResult();
            AccountDto response = AccountMapper.INSTANCE.toAccountDto(acct);
            return Optional.ofNullable(response);
        }catch(NoResultException nre){
            return Optional.empty();
        }
    }
    

    public Optional<AccountDto> findAccountById(JournalDto accountDto) {
        TypedQuery<Account> query = entityManager.createNamedQuery("findAcctById", Account.class);
        Account acct = query.setParameter("accountId",accountDto.accountId()).getSingleResult();
        AccountDto response = AccountMapper.INSTANCE.toAccountDto(acct);
        return Optional.ofNullable(response);
    }

    public List<AccountDto> findByAccountCustomerId(long customerId) {
        TypedQuery<Account> query = entityManager.createNamedQuery("findAcctByCustomerId", Account.class);
        List<Account> acct = query.setParameter("accountCustomerId", customerId).getResultList();
        List<AccountDto> accts = AccountMapper.INSTANCE.toAccountDtos(acct);
        return accts;

    }

    public int deleteById(long accountId) {
        Query query = entityManager.createNamedQuery("deleteById");
        return query.executeUpdate();
    }


    @Transactional(Transactional.TxType.REQUIRED)
    public void save(Account toMerge) {
        entityManager.merge(toMerge);
        logger.log(Logger.Level.DEBUG,String.format("Acount Saved: %s  - ",toMerge));
    }
}

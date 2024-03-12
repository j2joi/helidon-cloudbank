// Copyright (c) 2023, Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/

package helidon.cloudbank.journal;

import jakarta.persistence.Access;
import jakarta.persistence.AccessType;
import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import jakarta.persistence.*;
//import lombok.Data;
//import lombok.NoArgsConstructor;

@Entity(name = "Journal")
@Table(name = "JOURNAL")

@NamedQueries({
        @NamedQuery(name="getJournals",
                query = "Select a from Journal a"),
        @NamedQuery (name="findJournalById",
                query = "Select a from Journal a where a.journalId = :journalId"),
        // @NamedQuery(name="findAcctByCustomerId",
        //         query = "Select a from Journal a where a.customerId = :customerId"),
        @NamedQuery(name = "deleteById",
                query = "Delete from Journal a where a.accountId = :accountId"),
        @NamedQuery(name = "findByAccountId",
                query = "Select a from Journal a where a.accountId = :accountId"),
        @NamedQuery(name = "findJournalByLraIdAndJournalType",
                query = "Select a from Journal a where a.lraId = :lraId and a.journalType = :journalType")
})
// @Data
// @NoArgsConstructor
public class Journal {

    public static final String DEPOSIT = "Deposit";
    public static final String WITHDRAW = "Withdraw";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "JOURNAL_ID")
    private long journalId;

    // type is withdraw or deposit
    @Column(name = "JOURNAL_TYPE")
    private String journalType;

    @Column(name = "ACCOUNT_ID")
    private long accountId;

    @Column(name = "LRA_ID")
    private String lraId;

    @Column(name = "LRA_STATE")
    private String lraState;

    @Column(name = "JOURNAL_AMOUNT")
    private long journalAmount;

    /**
     * Create Journal Object.
     * 
     * @param journalType   Journal Type
     * @param accountId     Account Id
     * @param journalAmount Amount
     * @param lraId         LRA Id
     * @param lraState      State
     */
    public Journal(String journalType, long accountId, long journalAmount, String lraId, String lraState) {
        this.journalType = journalType;
        this.accountId = accountId;
        this.lraId = lraId;
        this.lraState = lraState;
        this.journalAmount = journalAmount;
    }

    public long getJournalId() {
        return journalId;
    }

    public void setJournalId(long journalId) {
        this.journalId = journalId;
    }

    public String getJournalType() {
        return journalType;
    }

    public long getAccountId() {
        return accountId;
    }

    public void setAccountId(long accountId) {
        this.accountId = accountId;
    }

    public String getLraId() {
        return lraId;
    }

    public void setLraId(String lraId) {
        this.lraId = lraId;
    }

    public String getLraState() {
        return lraState;
    }

    public void setLraState(String lraState) {
        this.lraState = lraState;
    }

    public long getJournalAmount() {
        return journalAmount;
    }

    public void setJournalAmount(long journalAmount) {
        this.journalAmount = journalAmount;
    }

    /**
     * Create Journal object.
     * 
     * @param journalType   Journal Type
     * @param accountId     Account Id
     * @param journalAmount Amount
     */
    public Journal(String journalType, long accountId, long journalAmount) {
        this.journalType = journalType;
        this.accountId = accountId;
        this.journalAmount = journalAmount;
    }

    public Journal() {
        // super();
    }

    public void setJournalType(String journalType) {
        this.journalType = journalType;
    }
}
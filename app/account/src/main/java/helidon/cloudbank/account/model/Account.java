// Copyright (c) 2023, Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/

package helidon.cloudbank.account.model;

import java.math.BigDecimal;
import java.util.Date;

import io.helidon.inject.api.Injector.Strategy;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

@Entity(name = "Account")
@Table(name = "ACCOUNTS")
@NamedQueries({
        @NamedQuery(name="getAccounts",
                query = "Select a from Account a"),
        @NamedQuery (name="findAcctById",
                query = "Select a from Account a where a.accountId = :accountId"),
        @NamedQuery(name="findAcctByCustomerId",
                query = "Select a from Account a where a.accountCustomerId = :accountCustomerId"),
        @NamedQuery(name = "deleteById",
            query = "Delete from Account a where a.accountId = :accountId")
})

public class Account {

    // @Id
    // @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="account_sequence")
    @SequenceGenerator(name="account_sequence",sequenceName="ACCT_SEQ", allocationSize=1, initialValue=8)
    @Column(name = "ACCOUNT_ID", nullable = false, updatable = false)
    private long accountId;

    @Column(name = "ACCOUNT_NAME")
    private String accountName;

    @Column(name = "ACCOUNT_TYPE")
    private String accountType;

    @Column(name = "CUSTOMER_ID")
    private long accountCustomerId;

    @Column(name = "ACCOUNT_OPENED_DATE", updatable = false, insertable = false)
    private Date accountOpenedDate;

    @Column(name = "ACCOUNT_OTHER_DETAILS")
    private String accountOtherDetails;

    @Column(name = "ACCOUNT_BALANCE")
    private BigDecimal accountBalance;

    public long getAccountId() {
        return accountId;
    }

    public void setAccountId(long accountId) {
        this.accountId = accountId;
    }

    public String getAccountName() {
        return accountName;
    }

    public void setAccountName(String accountName) {
        this.accountName = accountName;
    }

    public String getAccountType() {
        return accountType;
    }

    public void setAccountType(String accountType) {
        this.accountType = accountType;
    }

    public long getAccountCustomerId() {
        return accountCustomerId;
    }

    public void setAccountCustomerId(long accountCustomerId) {
        this.accountCustomerId = accountCustomerId;
    }

    public Date getAccountOpenedDate() {
        return accountOpenedDate;
    }

    public void setAccountOpenedDate(Date accountOpenedDate) {
        this.accountOpenedDate = accountOpenedDate;
    }

    public String getAccountOtherDetails() {
        return accountOtherDetails;
    }

    public void setAccountOtherDetails(String accountOtherDetails) {
        this.accountOtherDetails = accountOtherDetails;
    }

    public BigDecimal getAccountBalance() {
        return accountBalance;
    }

    public void setAccountBalance(BigDecimal accountBalance) {
        this.accountBalance = accountBalance;
    }

    /**
     * Create Account object.
     * 
     * @param accountName         Account name
     * @param accountType         Account Type
     * @param accountOtherDetails Other details about account
     * @param accountCustomerId   Account Customer ID
     */
    public Account(String accountName, String accountType, String accountOtherDetails, long accountCustomerId) {
        this.accountName = accountName;
        this.accountType = accountType;
        this.accountOtherDetails = accountOtherDetails;
        this.accountCustomerId = accountCustomerId;
    }

    public Account() {
        super();
    }
    @Override
    public String toString(){
        return new StringBuilder()
        .append("accountName:"+accountName)
        .append("accountType:"+accountType)
        .append("accountOtherDetails:"+accountCustomerId)
        .append("accountId:"+accountId)
        .toString();
    }
}
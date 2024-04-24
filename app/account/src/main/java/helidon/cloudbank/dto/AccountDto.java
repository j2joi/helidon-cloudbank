package helidon.cloudbank.dto;

import java.math.BigDecimal;
import java.util.Date;
import java.util.Objects;

public class AccountDto {

    private BigDecimal accountBalance;
    private long accountId;
    private long accountCustomerId;
    private String accountName;
    private Date accountOpenedDate;
    private String accountOtherDetails;
    private String accountType;

    public AccountDto() {
    }

    public BigDecimal getAccountBalance() {
        return accountBalance;
    }

    public void setAccountBalance(BigDecimal accountBalance) {
        this.accountBalance = accountBalance;
    }

    public long getAccountId() {
        return accountId;
    }

    public void setAccountId(long accountId) {
        this.accountId = accountId;
    }

    public long getAccountCustomerId() {
        return accountCustomerId;
    }

    public void setAccountCustomerId(long accountCustomerId) {
        this.accountCustomerId = accountCustomerId;
    }

    public String getAccountName() {
        return accountName;
    }

    public void setAccountName(String accountName) {
        this.accountName = accountName;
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

    public String getAccountType() {
        return accountType;
    }

    public void setAccountType(String accountType) {
        this.accountType = accountType;
    }

    @Override
    public String toString() {
        return "AccountDto{" +
                "accountBalance=" + accountBalance +
                ", accountId=" + accountId +
                ", accountCustomerId=" + accountCustomerId +
                ", accountName='" + accountName + '\'' +
                ", accountOpenedDate=" + accountOpenedDate +
                ", accountOtherDetails='" + accountOtherDetails + '\'' +
                ", accountType='" + accountType + '\'' +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AccountDto that)) return false;
        return getAccountId() == that.getAccountId() && getAccountCustomerId() == that.getAccountCustomerId();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getAccountId(), getAccountCustomerId());
    }
}

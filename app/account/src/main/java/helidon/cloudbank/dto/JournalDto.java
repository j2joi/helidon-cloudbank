package helidon.cloudbank.dto;

import java.math.BigDecimal;
import java.util.Objects;

public class JournalDto {

    private long accountId;
    private BigDecimal journalAmount;
    private long journalId;
    private String journalType;
    private String lraId;
    private String lraState;

    public JournalDto() {
    }

    public long getAccountId() {
        return accountId;
    }

    public void setAccountId(long accountId) {
        this.accountId = accountId;
    }

    public BigDecimal getJournalAmount() {
        return journalAmount;
    }

    public void setJournalAmount(BigDecimal journalAmount) {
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

    public void setJournalType(String journalType) {
        this.journalType = journalType;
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof JournalDto that)) return false;
        return getAccountId() == that.getAccountId() && getJournalId() == that.getJournalId() && Objects.equals(getJournalType(), that.getJournalType()) && Objects.equals(getLraId(), that.getLraId());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getAccountId(), getJournalId(), getJournalType(), getLraId());
    }

    @Override
    public String toString() {
        return "JournalDto{" +
                "accountId=" + accountId +
                ", journalAmount=" + journalAmount +
                ", journalId=" + journalId +
                ", journalType='" + journalType + '\'' +
                ", lraId='" + lraId + '\'' +
                ", lraState='" + lraState + '\'' +
                '}';
    }
}

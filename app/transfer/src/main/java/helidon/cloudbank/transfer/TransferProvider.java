package helidon.cloudbank.transfer;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class TransferProvider {
    
    @Inject
    @ConfigProperty(name="app.depositUrl")
    private volatile String depositUrl;

    @Inject
    @ConfigProperty(name="app.withdrawUrl")
    private volatile String withdrawUrl;

    String getDepositUrl(){
        return depositUrl;
    }

    void setDepositUrl(String depositUrl){
        this.depositUrl = depositUrl;
    }

    String getWithdrawUrl(){
        return withdrawUrl;
    }

    void setWithdrawUrl(String withdrawUrl){
        this.withdrawUrl = withdrawUrl;
    }
    
}

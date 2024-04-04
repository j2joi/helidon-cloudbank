package helidon.cloudbank.config;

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

    public String getDepositUrl(){
        return depositUrl;
    }

    public void setDepositUrl(String depositUrl){
        this.depositUrl = depositUrl;
    }

    public String getWithdrawUrl(){
        return withdrawUrl;
    }

    public void setWithdrawUrl(String withdrawUrl){
        this.withdrawUrl = withdrawUrl;
    }
    
}

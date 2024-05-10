package helidon.cloudbank.bankfacade.config;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.eclipse.microprofile.config.inject.ConfigProperty;

@ApplicationScoped
public class BankServiceProvider {
    
    @Inject
    @ConfigProperty(name="app.accountUrl")
    private volatile String accountUrl;

    @Inject
    @ConfigProperty(name="app.transferUrl")
    private volatile String transferUrl;    

    public String getAccountUrl(){
        return accountUrl;
    }

    public void setAccountUrl(String accountUrl){
        this.accountUrl = accountUrl;
    }

    public String getTransferUrl(){
        return transferUrl;
    }

    public void setTransferUrl(String transferUrl){
        this.transferUrl = transferUrl;
    }    
}

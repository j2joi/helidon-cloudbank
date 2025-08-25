package helidon.cloudbank.agent.config;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.eclipse.microprofile.config.inject.ConfigProperty;

@ApplicationScoped
public class BankServiceProvider {
    
    @Inject
    @ConfigProperty(name="app.bankServicesUrl")
    private volatile String bankServicesUrl;    

    public String getBankServicesUrl(){
        return bankServicesUrl;
    }

    public void setBankServicesUrlUrl(String bankServicesUrl){
        this.bankServicesUrl = bankServicesUrl;
    }
    
}

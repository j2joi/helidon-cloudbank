package helidon.cloudbank.ai.config;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
    public class MLModelProvider {
    
    @Inject
    @ConfigProperty(name="ai.model.url")
    private volatile String modelURL;
    private volatile String name;

    public String getModelUrl(){
        return modelURL;
    }

    public void setModelUrl(String modelURL){
        this.modelURL = modelURL;
    }


    
}


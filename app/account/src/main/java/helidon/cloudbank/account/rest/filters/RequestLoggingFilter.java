package helidon.cloudbank.account.rest.filters;

import java.lang.System.Logger;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.ext.Provider;

@Provider
@Log
public class RequestLoggingFilter implements ContainerRequestFilter {
    private static final Logger logger = System.getLogger(RequestLoggingFilter.class.getName());
    @Override
    public void filter(ContainerRequestContext crc) {
        logger.log(Logger.Level.INFO, String.format(crc.getMethod() + " " + crc.getUriInfo().getAbsolutePath()));
        for (String key : crc.getHeaders().keySet()) {
            logger.log(Logger.Level.INFO,
                String.format("Header %s : %s", key, crc.getHeaders().get(key))
            );
        }
    }
}
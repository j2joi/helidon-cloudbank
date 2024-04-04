package helidon.cloudbank.transfer;

import java.util.logging.Level;
import java.util.logging.Logger;

import helidon.cloudbank.transfer.rest.TransferResource;
import io.helidon.microprofile.server.Server;
;

public class Main {

    private static final Logger logger = Logger.getLogger(TransferResource.class.getName());

    private Main() {
    }

    public static void main(final String[] args) {
        Server server = startServer();
        logger.log(Level.INFO, "Transfer service started at port {0}", Integer.toString(server.port()));
    }

    static Server startServer() {
        return Server.create().start();
    }
}

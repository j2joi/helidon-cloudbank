package helidon.cloudbank.transfer;

import io.helidon.microprofile.server.Server;

import static java.lang.System.Logger.Level.INFO;

public class Main {

    private static final System.Logger LOG = System.getLogger(Main.class.getName());  

    private Main() {
    }

    public static void main(final String[] args) {
        Server server = startServer();
        LOG.log(INFO, "Transfer service started at port {0}", Integer.toString(server.port()));
    }

    static Server startServer() {
        return Server.create().start();
    }
}

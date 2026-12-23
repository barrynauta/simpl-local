package eu.europa.ec.simpl.domebridge.stubs;

import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

import com.fasterxml.jackson.databind.JsonNode;
import com.github.tomakehurst.wiremock.WireMockServer;
import java.io.IOException;

/** Starts one stub: {@code dome} or {@code schemas}. */
public final class StubServer {

    private StubServer() {}

    public static void main(String[] args) throws IOException {
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 8080;
        start(args[0], port);
    }

    /** Starts the stub with this name; port 0 takes a free port. */
    public static WireMockServer start(String name, int port) throws IOException {
        StatefulStub stub = "dome".equals(name) ? new DomeStub(seed()) : new SchemaStub();
        WireMockServer server = new WireMockServer(options()
                .port(port)
                .usingFilesUnderClasspath(name)
                .maxRequestJournalEntries(10_000)
                .extensions(stub, new StubAdmin(stub)));
        server.start();
        return server;
    }

    private static JsonNode seed() throws IOException {
        try (var in = StubServer.class.getResourceAsStream("/seed-offerings.json")) {
            return StatefulStub.JSON.readTree(in);
        }
    }
}

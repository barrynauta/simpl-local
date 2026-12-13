package eu.europa.ec.simpl.schemamanager.support;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The shared stub of every dependency outside the store: JWKS, Vocabulary Manager, Identity
 * Provider, Authentication Provider, Apprise and a webhook receiver.
 */
public final class TestStubs {

    public static final String EMPTY_COLLECTION =
            "{\"items\":[],\"page\":1,\"total\":0,\"pageSize\":20,\"totalPages\":0}";

    /** HTTP status the webhook receiver answers with; tests change it. */
    public static final AtomicInteger HOOK_STATUS = new AtomicInteger(200);

    private static StubHttpServer server;

    private TestStubs() {}

    public static synchronized StubHttpServer server() {
        if (server == null) {
            try {
                server = new StubHttpServer();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            server.on("/jwks", r -> StubHttpServer.Answer.json(Tokens.jwks()))
                    .on("/vocabulary/", r -> StubHttpServer.Answer.json(EMPTY_COLLECTION))
                    .on(
                            "/idp/participants",
                            r -> StubHttpServer.Answer.json(
                                    """
                            {"content":[
                              {"id":"provider-1","contactEmail":"provider1@example.org"},
                              {"id":"consumer-1","contactEmail":"consumer1@example.org"},
                              {"id":"provider-2","contactEmail":""},
                              {"id":"provider-3","contactEmail":"provider3@example.org"}
                            ],"totalPages":1}
                            """))
                    .on(
                            "/auth/participants/provider-1/",
                            r -> StubHttpServer.Answer.json("[{\"code\":\"DATA_PROVIDER\",\"enabled\":true}]"))
                    .on(
                            "/auth/participants/consumer-1/",
                            r -> StubHttpServer.Answer.json(
                                    "[{\"code\":\"CONSUMER\",\"enabled\":true},{\"code\":\"DATA_PROVIDER\",\"enabled\":false}]"))
                    .on(
                            "/auth/participants/provider-2/",
                            r -> StubHttpServer.Answer.json("[{\"code\":\"APP_PROVIDER\",\"enabled\":true}]"))
                    .on(
                            "/auth/participants/provider-3/",
                            r -> StubHttpServer.Answer.json("[{\"code\":\"INFRA_PROVIDER\",\"enabled\":true}]"))
                    .on("/apprise/notify", r -> StubHttpServer.Answer.json("{}"))
                    .on("/hook", r -> new StubHttpServer.Answer(HOOK_STATUS.get(), "application/json", ""));
        }
        return server;
    }

    public static String url(String path) {
        return server().baseUrl() + path;
    }

    /** @return recorded requests whose path starts with the prefix */
    public static List<StubHttpServer.Recorded> requests(String pathPrefix) {
        return server().requests().stream()
                .filter(r -> r.path().startsWith(pathPrefix))
                .toList();
    }

    public static void reset() {
        server().requests().clear();
        HOOK_STATUS.set(200);
    }
}

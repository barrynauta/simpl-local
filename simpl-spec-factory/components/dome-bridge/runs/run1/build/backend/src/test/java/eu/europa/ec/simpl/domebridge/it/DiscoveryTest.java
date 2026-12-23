package eu.europa.ec.simpl.domebridge.it;

import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jose.jwk.RSAKey;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DiscoveryTest extends BridgeTest {

    private static final String SANDBOX = "{\"environment\":\"sandbox\"}";
    private static final String OTHER = "{\"environment\":\"notoken\"}";
    private static final String PATH = "/discoveryConfiguration";

    @Test
    @DisplayName("DOME-1/AC1, AC2, AC3: the declared environments, for a Federation Manager only")
    void environments() {
        Answer answer = fm("GET", "/domeEnvironments", null).is(200);
        assertThat(answer.text("items.0.name")).isEqualTo("sandbox");
        assertThat(answer.text("items.0.baseUrl")).isEqualTo(DOME.baseUrl());
        assertThat(answer.text("items.0.tokenUrl")).isEqualTo(DOME.baseUrl() + "/oauth2/token");
        assertThat(answer.text("items.1.name")).isEqualTo("notoken");
        assertThat(answer.body().at("/items/1").has("tokenUrl")).isFalse();
        call("norole1", "GET", "/domeEnvironments", null).isProblem(403, "forbidden");
        call(null, "GET", "/domeEnvironments", null).isProblem(401, "unauthorized");
    }

    @Test
    @DisplayName("DOME-2/AC1, AC2, AC8: enabling loads the schema, stores version 1 and is audited")
    void enable() {
        Answer answer = fm("PUT", PATH, SANDBOX).is(201);

        assertThat(answer.etag()).isEqualTo("\"1\"");
        assertThat(answer.text("environment")).isEqualTo("sandbox");
        assertThat(answer.text("version")).isEqualTo("1");
        assertThat(answer.text("updatedBy")).isEqualTo("fm1");
        assertThat(state(SCHEMAS).at("/0/type").stringValue()).isEqualTo("DOME_SEARCH");
        assertThat(state(SCHEMAS).at("/0/version").stringValue()).isEqualTo(answer.text("searchSchemaVersion"));
        assertThat(audit()).containsExactly("fm1 putDiscoveryConfiguration discoveryConfiguration success");
    }

    @Test
    @DisplayName("DOME-2/AC3 to AC7: a refused request stores nothing")
    void refusedEnable() {
        fm("PUT", PATH, "{\"environment\":\"unknown-env\"}").isProblem(422, "unknownEnvironment");
        fm("PUT", PATH, "{}").names("environment");
        fm("PUT", PATH, "").names("body", "environment");
        call("qma1", "PUT", PATH, SANDBOX).isProblem(403, "forbidden");
        call(null, "PUT", PATH, SANDBOX).isProblem(401, "unauthorized");
        schemaFault("\"status\":503");
        fm("PUT", PATH, SANDBOX).isProblem(502, "schemaNotLoaded");

        fm("GET", PATH, null).isProblem(404, "notFound");
        assertThat(audit()).hasSize(6).allMatch(entry -> entry.endsWith(" failure"));
        assertThat(audit()).anyMatch(entry -> entry.startsWith("anonymous "));
    }

    @Test
    @DisplayName("DOME-3/AC1 to AC4: the configuration, its version and the default quick-search attributes")
    void read() {
        fm("GET", PATH, null).isProblem(404, "notFound");
        enableDiscovery();
        fm("PUT", PATH, SANDBOX, "\"1\"").is(200);
        fm("PUT", PATH, SANDBOX, "\"2\"").is(200);

        Answer answer = fm("GET", PATH, null).is(200);
        assertThat(answer.etag()).isEqualTo("\"3\"");
        assertThat(answer.text("version")).isEqualTo("3");
        assertThat(answer.body().path("quickSearchAttributes").valueStream().map(a -> a.stringValue()))
                .containsExactly("name", "description", "category.name", "productSpecification.name");
        call(null, "GET", PATH, null).isProblem(401, "unauthorized");
        call("publisher1", "GET", PATH, null).isProblem(403, "forbidden");
    }

    @Test
    @DisplayName("DOME-4/AC1, AC2, AC3: a change needs the version that was read")
    void change() {
        enableDiscovery();
        fm("PUT", PATH, OTHER).isProblem(428, "versionRequired");
        fm("PUT", PATH, OTHER, "\"7\"").isProblem(412, "versionMismatch");
        assertThat(fm("GET", PATH, null).text("environment")).isEqualTo("sandbox");

        Answer changed = fm("PUT", PATH, OTHER, "\"1\"").is(200);
        assertThat(changed.etag()).isEqualTo("\"2\"");
        assertThat(changed.text("environment")).isEqualTo("notoken");
        fm("PUT", PATH, "{\"environment\":\"unknown-env\"}", "\"2\"").isProblem(422, "unknownEnvironment");
    }

    @Test
    @DisplayName("DOME-4/AC4: of simultaneous changes exactly one wins, and of simultaneous first requests too")
    void simultaneous() {
        assertThat(statusesOf(8, () -> fm("PUT", PATH, SANDBOX))).containsOnlyOnce(201);
        List<Integer> statuses = statusesOf(8, () -> fm("PUT", PATH, OTHER, "\"1\""));
        assertThat(statuses).containsOnlyOnce(200);
        assertThat(statuses.stream().filter(status -> status == 412)).hasSize(7);
    }

    private static List<Integer> statusesOf(int count, java.util.function.Supplier<Answer> call) {
        List<CompletableFuture<Integer>> calls = IntStream.range(0, count)
                .mapToObj(i -> CompletableFuture.supplyAsync(() -> call.get().status()))
                .toList();
        return calls.stream().map(CompletableFuture::join).toList();
    }

    @Test
    @DisplayName("DOME-5/AC1, AC3 to AC7: removal needs the version; a new configuration starts at version 1 (D24)")
    void remove() {
        fm("DELETE", PATH, null, "\"1\"").isProblem(404, "notFound");
        enableDiscovery();
        fm("DELETE", PATH, null).isProblem(428, "versionRequired");
        fm("DELETE", PATH, null, "\"4\"").isProblem(412, "versionMismatch");
        call("norole1", "DELETE", PATH, null, "If-Match", "\"1\"").isProblem(403, "forbidden");
        call(null, "DELETE", PATH, null).isProblem(401, "unauthorized");
        fm("GET", PATH, null).is(200);

        fm("DELETE", PATH, null, "\"1\"").is(204);
        fm("GET", PATH, null).isProblem(404, "notFound");
        fm("PUT", PATH, SANDBOX, "\"1\"").isProblem(412, "versionMismatch");
        enableDiscovery();
    }

    @Test
    @DisplayName("D3: a token must be signed by the realm, name its issuer and not be expired for over 30 seconds")
    void tokens() {
        Instant later = Instant.now().plusSeconds(60);
        RSAKey otherKey = Fakes.newKey();
        withToken(Fakes.token("fm1", Fakes.ISSUER, Instant.now().minusSeconds(10), Fakes.KEY))
                .is(200);
        withToken(Fakes.token("fm1", Fakes.ISSUER, Instant.now().minusSeconds(45), Fakes.KEY))
                .isProblem(401, "unauthorized");
        withToken(Fakes.token("fm1", "https://other.example", later, Fakes.KEY)).isProblem(401, "unauthorized");
        withToken(Fakes.token("fm1", Fakes.ISSUER, later, otherKey)).isProblem(401, "unauthorized");
        Answer garbage = withToken("no-token").isProblem(401, "unauthorized");
        assertThat(garbage.http().headers().firstValue("WWW-Authenticate")).hasValue("Bearer");
    }

    private Answer withToken(String token) {
        return callWithToken(token, "GET", "/domeEnvironments", null);
    }
}

package eu.europa.ec.simpl.offboarding.client;

import static eu.europa.ec.simpl.offboarding.client.StubServer.json;
import static eu.europa.ec.simpl.offboarding.client.StubServer.status;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import eu.europa.ec.simpl.offboarding.domain.Model.ParticipantStatus;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ClientTest {
    static StubServer wm;
    HttpCaller http;
    Neighbours n;
    final CallContext ctx = new CallContext(
            "corr-1",
            "00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-01",
            null,
            Instant.now().plusSeconds(60));

    @BeforeAll
    static void start() throws Exception {
        wm = new StubServer();
    }

    @AfterAll
    static void stop() {
        wm.close();
    }

    @BeforeEach
    void setUp() throws Exception {
        wm.reset();
        http = new HttpCaller(
                HttpClient.newHttpClient(),
                Duration.ofMillis(800),
                List.of(Duration.ofMillis(50), Duration.ofMillis(100)));
        TokenProvider tokens = mock(TokenProvider.class);
        when(tokens.service()).thenReturn("svc");
        String base = wm.base();
        n = new Neighbours(http, tokens, base + "/idp", base + "/cat", base + "/onb", base + "/ur/");
    }

    URI u(String path) {
        return URI.create(wm.base() + path);
    }

    @Test
    void retriesOn503ThenSucceedsAndSendsCorrelation() throws Exception { // OFFB-7/AC8, D127
        wm.on("GET /x", status(503), json("fine"));
        HttpCaller.Response r = http.call("GET", u("/x"), Map.of(), null, ctx, true);
        assertThat(r.status()).isEqualTo(200);
        var seen = wm.requests("GET", "/x");
        assertThat(seen).hasSize(2);
        assertThat(seen.get(1).header("X-Correlation-Id")).isEqualTo("corr-1");
        assertThat(seen.get(1).header("traceparent")).startsWith("00-");
    }

    @Test
    void noRetryOn500AndAtMostThreeCalls() throws Exception { // OFFB-7/AC9
        wm.on("GET /e", status(500));
        assertThat(http.call("GET", u("/e"), Map.of(), null, ctx, true).status())
                .isEqualTo(500);
        assertThat(wm.requests("GET", "/e")).hasSize(1);
        wm.on("GET /u", status(504));
        http.call("GET", u("/u"), Map.of(), null, ctx, true);
        assertThat(wm.requests("GET", "/u")).hasSize(3);
    }

    @Test
    void timeoutIsRetriedThenFails() { // A22
        wm.on("GET /slow", new StubServer.Answer(200, "{}", 2000));
        assertThatThrownBy(() -> http.call("GET", u("/slow"), Map.of(), null, ctx, true))
                .isInstanceOf(CallFailure.class)
                .matches(e -> ((CallFailure) e).kind() == CallFailure.Kind.TIMEOUT);
        assertThat(wm.requests("GET", "/slow")).hasSize(3);
    }

    @Test
    void deadlinePassedMakesNoCall() {
        CallContext past = ctx.withDeadline(Instant.now().minusSeconds(1));
        assertThatThrownBy(() -> http.call("GET", u("/z"), Map.of(), null, past, true))
                .matches(e -> ((CallFailure) e).kind() == CallFailure.Kind.DEADLINE);
    }

    @Test
    void connectionRefusedIsConnectFailure() {
        assertThatThrownBy(() -> http.call("GET", URI.create("http://127.0.0.1:1/x"), Map.of(), null, ctx, false))
                .matches(e -> ((CallFailure) e).kind() == CallFailure.Kind.CONNECT);
    }

    @Test
    void participantIsParsedWithRolesAndAgents() throws Exception { // OFFB-6/AC5
        wm.on(
                "GET /idp/participants/p1",
                json(
                        "{\"id\":\"p1\",\"organization\":\"ACME\","
                                + "\"status\":\"ACTIVE\",\"isAuthority\":false,\"participantRoles\":[\"CONSUMER\"],"
                                + "\"agents\":[{\"tier2Fqdn\":\"agent-a.example\",\"credentialId\":\"z1\",\"credentialStatus\":\"VALID\"}]}"));
        var p = n.participant("p1", ctx).value();
        assertThat(p.isProvider()).isFalse();
        assertThat(p.agents()).hasSize(1);
        assertThat(p.applicantEmail()).isNull();
        wm.on("GET /idp/participants/p2", json("{\"id\":\"p2\",\"status\":\"OFFBOARDING\"}"));
        assertThat(n.participant("p2", ctx).value().isProvider()).isTrue();
        wm.on("GET /idp/participants/p3", status(404));
        assertThat(n.participant("p3", ctx).notFound()).isTrue();
        wm.on("GET /idp/participants/p4", json("{\"id\":\"p4\",\"status\":\"WEIRD\"}"));
        assertThatThrownBy(() -> n.participant("p4", ctx)).isInstanceOf(Neighbours.BadAnswer.class);
        wm.on("GET /idp/participants/p5/status", json("{\"id\":\"p5\",\"status\":\"OFFBOARDED\"}"));
        assertThat(n.status("p5", ctx)).isEqualTo(ParticipantStatus.OFFBOARDED);
    }

    @Test
    void credentialListIsPagedUntilShortPage() throws Exception { // D149
        StringBuilder items = new StringBuilder();
        for (int i = 0; i < 100; i++) {
            items.append(i == 0 ? "" : ",")
                    .append("{\"credentialId\":\"c")
                    .append(i)
                    .append("\",\"status\":\"VALID\"}");
        }
        String page0 = null;
        String page1 = null;
        // keys include the query, so register both pages by exact query after a first probe
        wm.on(
                "GET /idp/participants/p/credentials",
                json("{\"items\":[{\"credentialId\":\"x\",\"status\":\"VALID\"}]}"));
        for (String q : new String[] {
            "status=VALID&page=0&pageSize=100",
            "page=0&pageSize=100&status=VALID",
            "status=VALID&pageSize=100&page=0",
            "page=0&status=VALID&pageSize=100"
        }) {
            wm.on("GET /idp/participants/p/credentials?" + q, json("{\"items\":[" + items + "]}"));
        }
        assertThat(n.credentials("p", "VALID", "ex", ctx)).hasSize(101);
        var seen = wm.requests("GET", "/idp/participants/p/credentials");
        assertThat(seen).hasSize(2);
        assertThat(seen.get(0).uri()).contains("pageSize=100").contains("page=0");
        assertThat(seen.get(1).uri()).contains("page=1");
        assertThat(seen.get(0).header("Authorization")).isEqualTo("Bearer ex");
        assertThat(page0).isNull();
        assertThat(page1).isNull();
    }

    @Test
    void catalogueAnswerMustMatchContract() { // OFFB-7/AC11, C5
        wm.on(
                "GET /cat/participants/26fa5d4f-ff89-490d-ba3e-fac0a33cb26f/activeResourceDescriptionSummary",
                json("{\"participantId\":\"26fa5d4f-ff89-490d-ba3e-fac0a33cb26f\",\"active\":2,"
                        + "\"countedAt\":\"2026-12-04T10:00:00Z\"}"));
        assertThat(n.activeResourceDescriptions("26fa5d4f-ff89-490d-ba3e-fac0a33cb26f", ctx))
                .isEqualTo(2);
        wm.on("GET /cat/participants/q/activeResourceDescriptionSummary", status(409));
        assertThat(n.activeResourceDescriptions("q", ctx)).isNull();
        wm.on("GET /cat/participants/r/activeResourceDescriptionSummary", json("{\"active\":-1}"));
        assertThat(n.activeResourceDescriptions("r", ctx)).isNull();
    }

    @Test
    void usersAreWrittenBackWholeWithOperatorHeader() throws Exception { // OFFB-10/AC1, AC11, A27
        wm.on(
                "GET /ur/users/u1",
                json(
                        "{\"id\":\"u1\",\"username\":\"a\",\"email\":\"a@x\",\"roles\":[\"R1\",\"R2\"],\"enabled\":true}"));
        wm.on("PUT /ur/users/u1", status(204));
        var usr = n.user("u1", "op-1", ctx).value();
        assertThat(n.disableUser(usr, "op-1\r\n", ctx)).isEqualTo(204);
        var put = wm.requests("PUT", "/ur/users/u1").get(0);
        assertThat(put.header("X-Simpl-Operator-Id")).isEqualTo("op-1");
        assertThat(put.body())
                .contains("\"enabled\":false")
                .contains("\"roles\":[\"R1\",\"R2\"]")
                .contains("\"username\":\"a\"");
        wm.on("GET /ur/users/u5", status(404));
        assertThat(n.user("u5", "op", ctx).notFound()).isTrue();
        wm.on("GET /onb/participants/p/tier1Users", json("{\"participantId\":\"p\",\"userIds\":[\"u1\"]}"));
        assertThat(n.tier1Users("p", ctx)).containsExactly("u1");
        wm.on("GET /onb/participants/q/tier1Users", json("{\"participantId\":\"q\"}"));
        assertThatThrownBy(() -> n.tier1Users("q", ctx)).isInstanceOf(Neighbours.BadAnswer.class);
    }

    @Test
    void credentialPatchCarriesReason() throws Exception { // OFFB-1/AC3
        wm.on("PATCH /idp/credentials/c1", json("{}"));
        assertThat(n.updateCredential("c1", "REVOKED", "Off-boarding attempt x: revoked", "ex", ctx))
                .isEqualTo(200);
        assertThat(wm.requests("PATCH", "/idp/credentials/c1").get(0).body())
                .contains("\"status\":\"REVOKED\"")
                .contains("\"reason\":\"Off-boarding attempt x: revoked\"");
        wm.on("GET /idp/credentials/c1", json("{\"credentialId\":\"c1\",\"status\":\"REVOKED\"}"));
        assertThat(n.credentialStatus("c1", "ex", ctx)).isEqualTo("REVOKED");
    }

    @Test
    void agentAnswerParsing() { // OFFB-7/AC7
        assertThat(AgentChecker.parse("{\"agreements\":1,\"negotiations\":2,\"countedAt\":\"2026-12-04T10:00:00Z\"}"))
                .isNotNull();
        assertThat(AgentChecker.parse("{\"agreements\":1,\"countedAt\":\"2026-12-04T10:00:00Z\"}"))
                .isNull();
        assertThat(AgentChecker.parse("{\"agreements\":-1,\"negotiations\":0,\"countedAt\":\"2026-12-04T10:00:00Z\"}"))
                .isNull();
        assertThat(AgentChecker.parse("not json")).isNull();
        assertThat(AgentChecker.bound(null, java.util.Set.of("z"))).isFalse();
    }

    @Test
    void addressGuard() throws Exception { // AD-25, OFFB-7/AC12, AC14
        AddressGuard g = new AddressGuard(
                List.of(".example"), List.of("127.0.0.0/8", "10.0.0.0/8", "fc00::/7"), List.of("172.30.0.0/16"));
        assertThat(g.hostAllowed("agent-a.example")).isTrue();
        assertThat(g.hostAllowed("agent-a.example.com")).isFalse();
        assertThat(g.hostAllowed("evil.org")).isFalse();
        assertThat(g.hostAllowed("bad host.example")).isFalse();
        assertThat(g.hostAllowed(null)).isFalse();
        assertThat(g.addressesAllowed("127.0.0.1")).isFalse();
        assertThat(g.addressesAllowed("198.18.0.5")).isTrue();
        assertThat(AddressGuard.inRange(InetAddress.getByName("10.1.2.3"), "10.0.0.0/8"))
                .isTrue();
        assertThat(AddressGuard.inRange(InetAddress.getByName("11.1.2.3"), "10.0.0.0/8"))
                .isFalse();
        assertThat(AddressGuard.inRange(InetAddress.getByName("172.30.4.4"), "172.30.0.0/16"))
                .isTrue();
        assertThat(AddressGuard.inRange(InetAddress.getByName("fd00::1"), "fc00::/7"))
                .isTrue();
        assertThat(AddressGuard.inRange(InetAddress.getByName("10.1.2.3"), "fc00::/7"))
                .isFalse();
    }

    @Test
    void breakerOpensAfterFiveConsecutiveFailures() { // D147
        CircuitBreakers b = new CircuitBreakers(5, Duration.ofSeconds(60));
        for (int i = 0; i < 4; i++) {
            b.failure("h");
        }
        assertThat(b.isOpen("h")).isFalse();
        b.success("h");
        for (int i = 0; i < 4; i++) {
            b.failure("h");
        }
        assertThat(b.isOpen("h")).isFalse();
        b.failure("h");
        assertThat(b.isOpen("h")).isTrue();
        assertThat(b.isOpen("other")).isFalse();
    }
}

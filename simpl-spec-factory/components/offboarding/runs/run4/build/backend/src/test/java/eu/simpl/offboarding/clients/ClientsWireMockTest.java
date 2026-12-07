package eu.simpl.offboarding.clients;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.patch;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.putRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.github.tomakehurst.wiremock.http.Fault;
import eu.simpl.offboarding.TestProps;
import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.CheckOutcome;
import eu.simpl.offboarding.domain.Participant;
import eu.simpl.offboarding.domain.Types.Check;
import eu.simpl.offboarding.domain.Types.CredentialStatus;
import eu.simpl.offboarding.domain.Types.Outcome;
import eu.simpl.offboarding.domain.Types.ParticipantRole;
import eu.simpl.offboarding.domain.Types.ParticipantStatus;
import eu.simpl.offboarding.observability.Json;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ClientsWireMockTest {

    static WireMockServer wm;
    static OffboardingProperties props;
    static NeighbourHttp http;

    TokenService tokens;
    IdpClient idp;
    final UUID pid = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @BeforeAll
    static void start() {
        wm = new WireMockServer(WireMockConfiguration.options().dynamicPort());
        wm.start();
        props = TestProps.of("http://localhost:" + wm.port());
        http = new NeighbourHttp(props);
    }

    @AfterAll
    static void stop() {
        wm.stop();
    }

    @BeforeEach
    void reset() {
        wm.resetAll();
        tokens = new TokenService(http, props);
        idp = new IdpClient(http, tokens, props);
        wm.stubFor(post(urlEqualTo("/token")).willReturn(aResponse().withStatus(200)
                .withBody("{\"access_token\":\"tok\",\"expires_in\":300}")));
    }

    private static Deadline deadline() {
        return Deadline.in(Duration.ofSeconds(20));
    }

    private static String ok(String body) {
        return body;
    }

    // ---- NeighbourHttp

    @Test
    void sendRetriesTransientThenSucceeds() {
        wm.stubFor(get("/x").inScenario("s").whenScenarioStateIs("Started").willReturn(aResponse().withStatus(503))
                .willSetStateTo("second"));
        wm.stubFor(get("/x").inScenario("s").whenScenarioStateIs("second").willReturn(aResponse().withStatus(200).withBody("hi")));
        var reply = http.send(NeighbourHttp.Call.get(URI.create(wm.baseUrl() + "/x"), "t"), deadline(), NeighbourHttp.WRITE_RETRY);
        assertThat(reply.ok()).isTrue();
        assertThat(reply.body()).isEqualTo("hi");
        wm.verify(2, getRequestedFor(urlEqualTo("/x")).withHeader("Authorization", equalTo("Bearer t")).withHeader("Accept", equalTo("application/json")));
    }

    @Test
    void sendGivesUpAfterConfiguredWaits() {
        wm.stubFor(get("/x").willReturn(aResponse().withStatus(503)));
        var reply = http.send(NeighbourHttp.Call.get(URI.create(wm.baseUrl() + "/x"), null), deadline(), NeighbourHttp.WRITE_RETRY);
        assertThat(reply.status()).isEqualTo(503);
        assertThat(reply.ok()).isFalse();
        wm.verify(3, getRequestedFor(urlEqualTo("/x")));
        wm.verify(0, getRequestedFor(urlEqualTo("/x")).withHeader("Authorization", containing("Bearer")));
    }

    @Test
    void sendDoesNotRetryOtherStatuses() {
        wm.stubFor(get("/x").willReturn(aResponse().withStatus(502)));
        assertThat(http.send(NeighbourHttp.Call.get(URI.create(wm.baseUrl() + "/x"), null), deadline(), NeighbourHttp.WRITE_RETRY).status()).isEqualTo(502);
        wm.verify(1, getRequestedFor(urlEqualTo("/x")));
        wm.resetRequests();
        assertThat(http.send(NeighbourHttp.Call.get(URI.create(wm.baseUrl() + "/x"), null), deadline(), NeighbourHttp.CHECK_RETRY).status()).isEqualTo(502);
        wm.verify(3, getRequestedFor(urlEqualTo("/x")));
    }

    @Test
    void connectionFaultIsNoAnswer() {
        wm.stubFor(get("/x").willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)));
        var reply = http.send(NeighbourHttp.Call.get(URI.create(wm.baseUrl() + "/x"), null), deadline(), Set.of());
        assertThat(reply.status()).isEqualTo(NeighbourHttp.NO_ANSWER);
        assertThat(reply.ok()).isFalse();
        assertThat(wm.getAllServeEvents().size()).isGreaterThanOrEqualTo(3);
    }

    @Test
    void passedDeadlineIsNoAnswerWithoutCall() {
        Deadline passed = Deadline.of(System.nanoTime() - 5_000_000_000L, Duration.ofSeconds(1));
        assertThat(http.once(NeighbourHttp.Call.get(URI.create(wm.baseUrl() + "/x"), null), passed).status()).isEqualTo(NeighbourHttp.NO_ANSWER);
        assertThat(wm.getAllServeEvents()).isEmpty();
    }

    @Test
    void deadlineStopsRetries() {
        wm.stubFor(get("/x").willReturn(aResponse().withStatus(503)));
        Deadline tight = Deadline.in(Duration.ofMillis(10));
        var reply = http.send(NeighbourHttp.Call.get(URI.create(wm.baseUrl() + "/x"), null), tight, NeighbourHttp.WRITE_RETRY);
        assertThat(reply.status()).isEqualTo(503);
        wm.verify(1, getRequestedFor(urlEqualTo("/x")));
    }

    @Test
    void jsonAndFormBodiesAndHeaders() {
        wm.stubFor(post("/p").willReturn(aResponse().withStatus(200)));
        wm.stubFor(put("/p").willReturn(aResponse().withStatus(200)));
        http.once(new NeighbourHttp.Call("POST", URI.create(wm.baseUrl() + "/p"), null, null, java.util.Map.of("X-A", "b"), "a=1"), deadline());
        http.once(new NeighbourHttp.Call("PUT", URI.create(wm.baseUrl() + "/p"), null, "{\"a\":1}", java.util.Map.of(), null), deadline());
        wm.verify(postRequestedFor(urlEqualTo("/p")).withHeader("Content-Type", equalTo("application/x-www-form-urlencoded")).withHeader("X-A", equalTo("b")));
        wm.verify(putRequestedFor(urlEqualTo("/p")).withHeader("Content-Type", equalTo("application/json")));
    }

    // ---- TokenService

    @Test
    void serviceTokenIsCachedPerScope() {
        assertThat(tokens.serviceToken("a:read", deadline())).contains("tok");
        assertThat(tokens.serviceToken("a:read", deadline())).contains("tok");
        wm.verify(1, postRequestedFor(urlEqualTo("/token")).withRequestBody(containing("scope=a%3Aread")).withRequestBody(containing("grant_type=client_credentials"))
                .withRequestBody(containing("client_id=offboarding-be")));
        assertThat(tokens.serviceToken("b:read", deadline())).contains("tok");
        wm.verify(2, postRequestedFor(urlEqualTo("/token")));
    }

    @Test
    void shortLivedTokenIsNotCached() {
        wm.stubFor(post(urlEqualTo("/token")).willReturn(aResponse().withStatus(200).withBody("{\"access_token\":\"t2\",\"expires_in\":5}")));
        assertThat(tokens.serviceToken("a", deadline())).contains("t2");
        assertThat(tokens.serviceToken("a", deadline())).contains("t2");
        wm.verify(2, postRequestedFor(urlEqualTo("/token")));
    }

    @Test
    void tokenFailures() {
        wm.stubFor(post(urlEqualTo("/token")).willReturn(aResponse().withStatus(401)));
        assertThat(tokens.serviceToken("a", deadline())).isEmpty();
        wm.stubFor(post(urlEqualTo("/token")).willReturn(aResponse().withStatus(200).withBody("not json")));
        assertThat(tokens.serviceToken("a", deadline())).isEmpty();
        wm.stubFor(post(urlEqualTo("/token")).willReturn(aResponse().withStatus(200).withBody("{\"access_token\":\"  \"}")));
        assertThat(tokens.serviceToken("a", deadline())).isEmpty();
        wm.stubFor(post(urlEqualTo("/token")).willReturn(aResponse().withStatus(200).withBody("{\"access_token\":5}")));
        assertThat(tokens.serviceToken("a", deadline())).isEmpty();
        wm.stubFor(post(urlEqualTo("/token")).willReturn(aResponse().withStatus(200).withBody("{\"expires_in\":5}")));
        assertThat(tokens.serviceToken("a", deadline())).isEmpty();
    }

    @Test
    void exchange() {
        assertThat(tokens.exchange(null, deadline())).isEmpty();
        wm.verify(0, postRequestedFor(urlEqualTo("/token")));
        assertThat(tokens.exchange("operator-token", deadline())).contains("tok");
        wm.verify(postRequestedFor(urlEqualTo("/token"))
                .withRequestBody(containing("grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Atoken-exchange"))
                .withRequestBody(containing("subject_token=operator-token"))
                .withRequestBody(containing("audience=identity-provider")));
        wm.stubFor(post(urlEqualTo("/token")).willReturn(aResponse().withStatus(400)));
        assertThat(tokens.exchange("operator-token", deadline())).isEmpty();
    }

    // ---- IdpClient

    private static String participantJson(String status) {
        return "{\"organization\":\"Acme\",\"applicantEmail\":\"a@b.example\",\"isAuthority\":true,\"status\":\"" + status
                + "\",\"participantRoles\":[\"CONSUMER\",\"BOGUS\"],\"agents\":[{\"tier2Fqdn\":\"a.example\",\"credentialId\":\"zid\",\"credentialStatus\":\"VALID\"},"
                + "{\"tier2Fqdn\":5,\"credentialStatus\":\"WEIRD\"}]}";
    }

    @Test
    void getParticipantFound() {
        wm.stubFor(get("/idp/participants/" + pid).willReturn(aResponse().withStatus(200).withBody(participantJson("ACTIVE"))));
        var read = idp.getParticipant(pid, deadline());
        assertThat(read).isInstanceOf(IdpClient.Found.class);
        Participant p = ((IdpClient.Found) read).participant();
        assertThat(p.id()).isEqualTo(pid);
        assertThat(p.organization()).isEqualTo("Acme");
        assertThat(p.applicantEmail()).isEqualTo("a@b.example");
        assertThat(p.isAuthority()).isTrue();
        assertThat(p.status()).isEqualTo(ParticipantStatus.ACTIVE);
        assertThat(p.roles()).containsExactly(ParticipantRole.CONSUMER);
        assertThat(p.agents()).hasSize(2);
        assertThat(p.agents().get(0)).isEqualTo(new Participant.Agent("a.example", "zid", CredentialStatus.VALID));
        assertThat(p.agents().get(1)).isEqualTo(new Participant.Agent(null, null, null));
        wm.verify(getRequestedFor(urlEqualTo("/idp/participants/" + pid)).withHeader("Authorization", equalTo("Bearer tok")));
    }

    @Test
    void getParticipantOtherAnswers() {
        wm.stubFor(get("/idp/participants/" + pid).willReturn(aResponse().withStatus(404)));
        assertThat(idp.getParticipant(pid, deadline())).isInstanceOf(IdpClient.NotFound.class);
        wm.stubFor(get("/idp/participants/" + pid).willReturn(aResponse().withStatus(500)));
        assertThat(((IdpClient.Unavailable) idp.getParticipant(pid, deadline())).cause()).isEqualTo("status 500");
        wm.stubFor(get("/idp/participants/" + pid).willReturn(aResponse().withStatus(200).withBody("[]")));
        assertThat(((IdpClient.Unavailable) idp.getParticipant(pid, deadline())).cause()).isEqualTo("invalid body");
        wm.stubFor(get("/idp/participants/" + pid).willReturn(aResponse().withStatus(200).withBody("{\"status\":\"NOPE\"}")));
        assertThat(idp.getParticipant(pid, deadline())).isInstanceOf(IdpClient.Unavailable.class);
        wm.stubFor(post(urlEqualTo("/token")).willReturn(aResponse().withStatus(500)));
        tokens = new TokenService(http, props);
        idp = new IdpClient(http, tokens, props);
        assertThat(((IdpClient.Unavailable) idp.getParticipant(pid, deadline())).cause()).isEqualTo("no service token");
    }

    @Test
    void statusReadAndWrite() {
        wm.stubFor(get("/idp/participants/" + pid + "/status").willReturn(aResponse().withStatus(200).withBody("{\"status\":\"OFFBOARDING\"}")));
        assertThat(idp.getStatus(pid, deadline())).contains(ParticipantStatus.OFFBOARDING);
        wm.stubFor(get("/idp/participants/" + pid + "/status").willReturn(aResponse().withStatus(200).withBody("{\"status\":\"X\"}")));
        assertThat(idp.getStatus(pid, deadline())).isEmpty();
        wm.stubFor(get("/idp/participants/" + pid + "/status").willReturn(aResponse().withStatus(200).withBody("")));
        assertThat(idp.getStatus(pid, deadline())).isEmpty();
        wm.stubFor(get("/idp/participants/" + pid + "/status").willReturn(aResponse().withStatus(404)));
        assertThat(idp.getStatus(pid, deadline())).isEmpty();

        wm.stubFor(put("/idp/participants/" + pid + "/status").willReturn(aResponse().withStatus(200)));
        assertThat(idp.setStatus(pid, ParticipantStatus.OFFBOARDED, deadline())).isTrue();
        wm.verify(putRequestedFor(urlEqualTo("/idp/participants/" + pid + "/status")).withRequestBody(equalTo("{\"status\":\"OFFBOARDED\"}")));
        wm.stubFor(put("/idp/participants/" + pid + "/status").willReturn(aResponse().withStatus(409)));
        assertThat(idp.setStatus(pid, ParticipantStatus.OFFBOARDED, deadline())).isFalse();
    }

    @Test
    void listCredentialsPages() {
        List<String> items = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            items.add("{\"credentialId\":\"c" + i + "\",\"status\":\"VALID\"}");
        }
        wm.stubFor(get(urlPathEqualTo("/idp/participants/" + pid + "/credentials")).withQueryParam("page", equalTo("0"))
                .willReturn(aResponse().withStatus(200).withBody("{\"items\":[" + String.join(",", items) + "]}")));
        wm.stubFor(get(urlPathEqualTo("/idp/participants/" + pid + "/credentials")).withQueryParam("page", equalTo("1"))
                .willReturn(aResponse().withStatus(200).withBody("{\"items\":[{\"credentialId\":\"last\"},{\"credentialId\":\"other\",\"status\":\"REVOKED\"},{\"status\":\"VALID\"}]}")));
        var result = idp.listCredentials(pid, CredentialStatus.VALID, "tok", deadline());
        assertThat(result).isPresent();
        assertThat(result.get()).hasSize(101);
        assertThat(result.get().get(100)).isEqualTo(new IdpClient.CredentialRef("last", CredentialStatus.VALID));
        wm.verify(getRequestedFor(urlPathEqualTo("/idp/participants/" + pid + "/credentials")).withQueryParam("status", equalTo("VALID"))
                .withQueryParam("pageSize", equalTo("100")));
    }

    @Test
    void listCredentialsFailures() {
        var path = "/idp/participants/" + pid + "/credentials";
        wm.stubFor(get(urlPathEqualTo(path)).willReturn(aResponse().withStatus(200).withBody("{}")));
        assertThat(idp.listCredentials(pid, CredentialStatus.VALID, "t", deadline())).contains(List.of());
        wm.stubFor(get(urlPathEqualTo(path)).willReturn(aResponse().withStatus(200).withBody("{\"items\":null}")));
        assertThat(idp.listCredentials(pid, CredentialStatus.VALID, "t", deadline())).contains(List.of());
        wm.stubFor(get(urlPathEqualTo(path)).willReturn(aResponse().withStatus(200).withBody("{\"items\":5}")));
        assertThat(idp.listCredentials(pid, CredentialStatus.VALID, "t", deadline())).isEmpty();
        wm.stubFor(get(urlPathEqualTo(path)).willReturn(aResponse().withStatus(200).withBody("[]")));
        assertThat(idp.listCredentials(pid, CredentialStatus.VALID, "t", deadline())).isEmpty();
        wm.stubFor(get(urlPathEqualTo(path)).willReturn(aResponse().withStatus(500)));
        assertThat(idp.listCredentials(pid, CredentialStatus.VALID, "t", deadline())).isEmpty();
    }

    @Test
    void credentialStatusAndPatch() {
        wm.stubFor(get("/idp/credentials/z%2Fa%20b").willReturn(aResponse().withStatus(200).withBody("{\"status\":\"SUSPENDED\"}")));
        assertThat(idp.getCredentialStatus("z/a b", "t", deadline())).contains(CredentialStatus.SUSPENDED);
        wm.stubFor(get("/idp/credentials/c1").willReturn(aResponse().withStatus(200).withBody("")));
        assertThat(idp.getCredentialStatus("c1", "t", deadline())).isEmpty();
        wm.stubFor(get("/idp/credentials/c2").willReturn(aResponse().withStatus(404)));
        assertThat(idp.getCredentialStatus("c2", "t", deadline())).isEmpty();

        wm.stubFor(patch("/idp/credentials/c1").willReturn(aResponse().withStatus(200)));
        assertThat(idp.patchCredential("c1", CredentialStatus.REVOKED, "why", "t", deadline())).isTrue();
        wm.verify(com.github.tomakehurst.wiremock.client.WireMock.patchRequestedFor(urlEqualTo("/idp/credentials/c1"))
                .withRequestBody(equalTo("{\"status\":\"REVOKED\",\"reason\":\"why\"}")));
        wm.stubFor(patch("/idp/credentials/c1").willReturn(aResponse().withStatus(409)));
        assertThat(idp.patchCredential("c1", CredentialStatus.REVOKED, "why", "t", deadline())).isFalse();
    }

    // ---- CatalogueClient

    private String catalogueBody(int active) {
        return "{\"participantId\":\"" + pid + "\",\"active\":" + active + ",\"countedAt\":\"2026-01-01T00:00:00Z\"}";
    }

    @Test
    void catalogueCheck() {
        CatalogueClient catalogue = new CatalogueClient(http, tokens, props);
        String path = "/cat/participants/" + pid + "/activeResourceDescriptionSummary";
        wm.stubFor(get(path).willReturn(aResponse().withStatus(200).withBody(catalogueBody(0))));
        assertThat(catalogue.check(pid, deadline())).isEqualTo(CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.PASSED));
        wm.stubFor(get(path).willReturn(aResponse().withStatus(200).withBody(catalogueBody(4))));
        assertThat(catalogue.check(pid, deadline())).isEqualTo(CheckOutcome.failed(Check.ACTIVE_RESOURCE_DESCRIPTIONS, 4));
        for (int status : new int[] {409, 404, 500}) {
            wm.stubFor(get(path).willReturn(aResponse().withStatus(status)));
            assertThat(catalogue.check(pid, deadline()).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
        }
        wm.stubFor(get(path).willReturn(aResponse().withStatus(200).withBody("{\"active\":1}")));
        assertThat(catalogue.check(pid, deadline()).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
        wm.stubFor(post(urlEqualTo("/token")).willReturn(aResponse().withStatus(500)));
        assertThat(new CatalogueClient(http, new TokenService(http, props), props).check(pid, deadline()).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
    }

    @Test
    void catalogueActiveCountValidation() {
        String ok = catalogueBody(2);
        assertThat(CatalogueClient.activeCount(Json.parse(ok))).isEqualTo(2);
        assertThat(CatalogueClient.activeCount(null)).isNull();
        assertThat(CatalogueClient.activeCount(Json.parse("[]"))).isNull();
        assertThat(CatalogueClient.activeCount(Json.parse(ok.replace("}", ",\"extra\":1}")))).isNull();
        assertThat(CatalogueClient.activeCount(Json.parse(catalogueBody(-1)))).isNull();
        assertThat(CatalogueClient.activeCount(Json.parse(ok.replace("\"active\":2", "\"active\":2.5")))).isNull();
        assertThat(CatalogueClient.activeCount(Json.parse(ok.replace("\"active\":2", "\"active\":\"2\"")))).isNull();
        assertThat(CatalogueClient.activeCount(Json.parse(ok.replace("\"active\":2", "\"active\":99999999999")))).isNull();
        assertThat(CatalogueClient.activeCount(Json.parse(ok.replace("\"2026-01-01T00:00:00Z\"", "5")))).isNull();
        assertThat(CatalogueClient.activeCount(Json.parse(ok.replace("\"" + pid + "\"", "5")))).isNull();
        assertThat(CatalogueClient.activeCount(Json.parse(ok.replace("countedAt", "other")))).isNull();
    }

    // ---- AccountClients

    @Test
    void recordedUserIds() {
        AccountClients accounts = new AccountClients(http, tokens, props);
        String path = "/onb/participants/" + pid + "/tier1Users";
        wm.stubFor(get(path).willReturn(aResponse().withStatus(200).withBody("{\"userIds\":[\"u1\",\"u2\",\"u1\"]}")));
        assertThat(accounts.recordedUserIds(pid, deadline())).contains(List.of("u1", "u2"));
        wm.stubFor(get(path).willReturn(aResponse().withStatus(200).withBody("{\"userIds\":[]}")));
        assertThat(accounts.recordedUserIds(pid, deadline())).contains(List.of());
        wm.stubFor(get(path).willReturn(aResponse().withStatus(200).withBody("{\"userIds\":[\"u1\",5]}")));
        assertThat(accounts.recordedUserIds(pid, deadline())).isEmpty();
        wm.stubFor(get(path).willReturn(aResponse().withStatus(200).withBody("{\"userIds\":\"u1\"}")));
        assertThat(accounts.recordedUserIds(pid, deadline())).isEmpty();
        wm.stubFor(get(path).willReturn(aResponse().withStatus(200).withBody("[]")));
        assertThat(accounts.recordedUserIds(pid, deadline())).isEmpty();
        wm.stubFor(get(path).willReturn(aResponse().withStatus(500)));
        assertThat(accounts.recordedUserIds(pid, deadline())).isEmpty();
        wm.stubFor(post(urlEqualTo("/token")).willReturn(aResponse().withStatus(500)));
        assertThat(new AccountClients(http, new TokenService(http, props), props).recordedUserIds(pid, deadline())).isEmpty();
    }

    @Test
    void disableAccount() {
        AccountClients accounts = new AccountClients(http, tokens, props);
        wm.stubFor(get("/ur/users/u%2F1").willReturn(aResponse().withStatus(200).withBody("{\"id\":\"u/1\",\"enabled\":true,\"federated\":false}")));
        wm.stubFor(put("/ur/users/u%2F1").willReturn(aResponse().withStatus(200)));
        assertThat(accounts.disable("u/1", "op-1", deadline())).isEqualTo(AccountClients.Disable.DISABLED);
        wm.verify(putRequestedFor(urlEqualTo("/ur/users/u%2F1")).withHeader("X-Simpl-Operator-Id", equalTo("op-1"))
                .withRequestBody(equalTo("{\"id\":\"u/1\",\"enabled\":false}")));
        wm.verify(getRequestedFor(urlEqualTo("/ur/users/u%2F1")).withHeader("X-Simpl-Operator-Id", equalTo("op-1")));

        wm.stubFor(put("/ur/users/u%2F1").willReturn(aResponse().withStatus(404)));
        assertThat(accounts.disable("u/1", "op-1", deadline())).isEqualTo(AccountClients.Disable.ALREADY_DONE);
        wm.stubFor(put("/ur/users/u%2F1").willReturn(aResponse().withStatus(500)));
        assertThat(accounts.disable("u/1", "op-1", deadline())).isEqualTo(AccountClients.Disable.FAILED);

        wm.stubFor(get("/ur/users/u%2F1").willReturn(aResponse().withStatus(200).withBody("{\"enabled\":false}")));
        assertThat(accounts.disable("u/1", "op-1", deadline())).isEqualTo(AccountClients.Disable.ALREADY_DONE);
        wm.stubFor(get("/ur/users/u%2F1").willReturn(aResponse().withStatus(404)));
        assertThat(accounts.disable("u/1", "op-1", deadline())).isEqualTo(AccountClients.Disable.ALREADY_DONE);
        wm.stubFor(get("/ur/users/u%2F1").willReturn(aResponse().withStatus(500)));
        assertThat(accounts.disable("u/1", "op-1", deadline())).isEqualTo(AccountClients.Disable.FAILED);
        wm.stubFor(get("/ur/users/u%2F1").willReturn(aResponse().withStatus(200).withBody("[]")));
        assertThat(accounts.disable("u/1", "op-1", deadline())).isEqualTo(AccountClients.Disable.FAILED);
        wm.stubFor(post(urlEqualTo("/token")).willReturn(aResponse().withStatus(500)));
        assertThat(new AccountClients(http, new TokenService(http, props), props).disable("u/1", "op-1", deadline())).isEqualTo(AccountClients.Disable.FAILED);
    }

    @Test
    void optionalHelper() {
        assertThat(Optional.of(ok("x"))).contains("x");
    }
}

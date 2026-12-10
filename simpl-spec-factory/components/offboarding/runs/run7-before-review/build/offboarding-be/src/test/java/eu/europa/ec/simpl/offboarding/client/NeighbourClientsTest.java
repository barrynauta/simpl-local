package eu.europa.ec.simpl.offboarding.client;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.patch;
import static com.github.tomakehurst.wiremock.client.WireMock.patchRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.putRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.tomakehurst.wiremock.WireMockServer;
import eu.europa.ec.simpl.offboarding.domain.Credential;
import eu.europa.ec.simpl.offboarding.domain.Enums.CredentialStatus;
import eu.europa.ec.simpl.offboarding.domain.Enums.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.ParticipantInfo;
import eu.europa.ec.simpl.offboarding.service.Deadline;
import eu.europa.ec.simpl.offboarding.service.NeighbourException;
import eu.europa.ec.simpl.offboarding.service.NeighbourException.Kind;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

class NeighbourClientsTest {
    static final WireMockServer WM = new WireMockServer(options().dynamicPort());
    static final ExecutorService EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();
    static final ServiceTokens TOKENS;
    static final TimeBox TIMEBOX = new TimeBox(EXECUTOR, Duration.ofSeconds(2));
    static final IdentityProviderClient IDP;
    static final GaNeighboursClient GA;

    static {
        WM.start();
        WM.stubFor(post("/token")
                .willReturn(okJson("{\"access_token\":\"svc\",\"token_type\":\"Bearer\",\"expires_in\":3600,"
                        + "\"issued_token_type\":\"urn:ietf:params:oauth:token-type:access_token\"}")));
        TOKENS = new ServiceTokens(url("/token"), "client", "secret", "aud");
        IDP = new IdentityProviderClient(rest("/idp"), TOKENS, TIMEBOX, 4096);
        GA = new GaNeighboursClient(rest("/cat"), rest("/onb"), rest("/ur"), TOKENS, TIMEBOX, 4096);
    }

    static String url(String path) {
        return "http://localhost:" + WM.port() + path;
    }

    static RestClient rest(String base) {
        return RestClient.builder()
                .baseUrl(url(base))
                .requestFactory(new HttpComponentsClientHttpRequestFactory(HttpClients.createDefault()))
                .build();
    }

    @AfterAll
    static void stop() {
        WM.stop();
        EXECUTOR.shutdown();
    }

    static void kind(ThrowingCallable call, Kind kind) {
        assertThatThrownBy(call)
                .isInstanceOf(NeighbourException.class)
                .extracting(e -> ((NeighbourException) e).kind())
                .isEqualTo(kind);
    }

    static Deadline d() {
        return Deadline.in(Duration.ofSeconds(5));
    }

    @Test
    void participants() {
        UUID id = UUID.randomUUID();
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + id))
                .withHeader("Authorization", equalTo("Bearer svc"))
                .willReturn(okJson("{\"organization\":\"Org\",\"applicantEmail\":\" \",\"isAuthority\":true,"
                        + "\"status\":\"ACTIVE\",\"participantRoles\":[\"PROVIDER\"],\"agents\":[{\"tier2Fqdn\":\"a.x\","
                        + "\"credentialId\":\"z1\",\"credentialStatus\":\"VALID\"}]}")));
        MDC.put("correlationId", "corr-1");
        ParticipantInfo p = IDP.getParticipant(id, d()).orElseThrow();
        MDC.clear();
        assertThat(p.id()).isEqualTo(id);
        assertThat(p.applicantEmail()).isNull();
        assertThat(p.isAuthority()).isTrue();
        assertThat(p.isProvider()).isTrue();
        assertThat(p.agents()).containsExactly(new ParticipantInfo.Agent("a.x", "z1", CredentialStatus.VALID));
        UUID bare = UUID.randomUUID();
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + bare))
                .willReturn(
                        okJson("{\"organization\":\"Org\",\"applicantEmail\":\"a@b\",\"status\":\"OFFBOARDING\"}")));
        ParticipantInfo q = IDP.getParticipant(bare, d()).orElseThrow();
        assertThat(q.applicantEmail()).isEqualTo("a@b");
        assertThat(q.isAuthority()).isFalse();
        assertThat(q.agents()).isEmpty();
        UUID missing = UUID.randomUUID();
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + missing))
                .willReturn(aResponse().withStatus(404)));
        assertThat(IDP.getParticipant(missing, d())).isEmpty();
        UUID broken = UUID.randomUUID();
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + broken))
                .willReturn(aResponse().withStatus(503)));
        kind(() -> IDP.getParticipant(broken, d()), Kind.TRANSIENT);
        UUID odd = UUID.randomUUID();
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + odd)).willReturn(okJson("[1]")));
        kind(() -> IDP.getParticipant(odd, d()), Kind.PERMANENT);
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + odd)).willReturn(okJson("{\"status\":\"GONE\"}")));
        kind(() -> IDP.getParticipant(odd, d()), Kind.PERMANENT);
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + odd))
                .willReturn(okJson("{\"status\":\"ACTIVE\",\"agents\":[{\"credentialStatus\":\"NOPE\"}]}")));
        kind(() -> IDP.getParticipant(odd, d()), Kind.PERMANENT);
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + odd)).willReturn(okJson("{not json")));
        kind(() -> IDP.getParticipant(odd, d()), Kind.PERMANENT);
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + odd))
                .willReturn(okJson("{\"status\":\"ACTIVE\",\"organization\":\"" + "x".repeat(5000) + "\"}")));
        kind(() -> IDP.getParticipant(odd, d()), Kind.PERMANENT);
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + odd))
                .willReturn(aResponse().withStatus(200)));
        kind(() -> IDP.getParticipant(odd, d()), Kind.PERMANENT);
    }

    @Test
    void statusAndCredentials() {
        UUID id = UUID.randomUUID();
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + id + "/status"))
                .willReturn(okJson("{\"status\":\"OFFBOARDED\"}")));
        assertThat(IDP.getStatus(id, d())).isEqualTo(ParticipantStatus.OFFBOARDED);
        WM.stubFor(put(urlPathEqualTo("/idp/participants/" + id + "/status"))
                .willReturn(aResponse().withStatus(204)));
        IDP.setStatus(id, ParticipantStatus.OFFBOARDING, d());
        WM.verify(putRequestedFor(urlPathEqualTo("/idp/participants/" + id + "/status"))
                .withRequestBody(equalToJson("{\"status\":\"OFFBOARDING\"}")));
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + id + "/status")).willReturn(okJson("{}")));
        kind(() -> IDP.getStatus(id, d()), Kind.PERMANENT);

        StringBuilder page = new StringBuilder("{\"items\":[");
        for (int i = 0; i < 100; i++) {
            page.append(i == 0 ? "" : ",")
                    .append("{\"credentialId\":\"c")
                    .append(i)
                    .append("\",\"status\":\"VALID\"}");
        }
        page.append("]}");
        IdentityProviderClient big = new IdentityProviderClient(rest("/idp"), TOKENS, TIMEBOX, 1 << 20);
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + id + "/credentials"))
                .withQueryParam("page", equalTo("0"))
                .withQueryParam("status", equalTo("VALID"))
                .withHeader("Authorization", equalTo("Bearer exch"))
                .willReturn(okJson(page.toString())));
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + id + "/credentials"))
                .withQueryParam("page", equalTo("1"))
                .willReturn(okJson("{\"items\":[{\"credentialId\":\"last\",\"status\":\"VALID\"}]}")));
        List<Credential> all = big.listCredentials(id, CredentialStatus.VALID, "exch", d());
        assertThat(all).hasSize(101);
        assertThat(all.get(100)).isEqualTo(new Credential("last", CredentialStatus.VALID));
        UUID other = UUID.randomUUID();
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + other + "/credentials"))
                .willReturn(okJson("{}")));
        kind(() -> IDP.listCredentials(other, CredentialStatus.VALID, "t", d()), Kind.PERMANENT);
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + other + "/credentials"))
                .willReturn(okJson("{\"items\":[{\"status\":\"VALID\"}]}")));
        kind(() -> IDP.listCredentials(other, CredentialStatus.VALID, "t", d()), Kind.PERMANENT);

        WM.stubFor(get(urlPathEqualTo("/idp/credentials/c1")).willReturn(okJson("{\"status\":\"REVOKED\"}")));
        assertThat(IDP.readCredential("c1", "t", d())).isEqualTo(CredentialStatus.REVOKED);
        WM.stubFor(patch(urlPathEqualTo("/idp/credentials/c1"))
                .willReturn(aResponse().withStatus(200)));
        IDP.updateCredential("c1", CredentialStatus.REVOKED, "why", "t", d());
        WM.verify(patchRequestedFor(urlPathEqualTo("/idp/credentials/c1"))
                .withRequestBody(equalToJson("{\"status\":\"REVOKED\",\"reason\":\"why\"}")));
        WM.stubFor(patch(urlPathEqualTo("/idp/credentials/c2"))
                .willReturn(aResponse().withStatus(409)));
        kind(() -> IDP.updateCredential("c2", CredentialStatus.REVOKED, "why", "t", d()), Kind.CONFLICT);
        IdentityProviderClient nowhere = new IdentityProviderClient(
                RestClient.builder().baseUrl("http://localhost:1").build(), TOKENS, TIMEBOX, 100);
        kind(() -> nowhere.readCredential("c1", "t", d()), Kind.TRANSIENT);
    }

    @Test
    void gaNeighbours() {
        UUID id = UUID.randomUUID();
        WM.stubFor(get(urlPathEqualTo("/cat/participants/" + id + "/activeResourceDescriptionSummary"))
                .willReturn(okJson(
                        "{\"participantId\":\"" + id + "\",\"active\":4,\"countedAt\":\"2026-01-01T00:00:00Z\"}")));
        assertThat(GA.activeResourceDescriptions(id, d())).isEqualTo(4);
        WM.stubFor(get(urlPathEqualTo("/onb/participants/" + id + "/tier1Users"))
                .willReturn(okJson("{\"userIds\":[\"u1\",\"u2\"]}")));
        assertThat(GA.tier1UserIds(id, d())).containsExactly("u1", "u2");
        for (String bad : List.of("{}", "{\"userIds\":\"u\"}", "{\"userIds\":[1]}", "{\"userIds\":[\" \"]}")) {
            WM.stubFor(get(urlPathEqualTo("/onb/participants/" + id + "/tier1Users"))
                    .willReturn(okJson(bad)));
            kind(() -> GA.tier1UserIds(id, d()), Kind.PERMANENT);
        }
        WM.stubFor(get(urlPathEqualTo("/onb/participants/" + id + "/tier1Users"))
                .willReturn(aResponse().withStatus(200)));
        kind(() -> GA.tier1UserIds(id, d()), Kind.PERMANENT);

        WM.stubFor(get(urlPathEqualTo("/ur/users/u1"))
                .withHeader(GaNeighboursClient.OPERATOR_HEADER, equalTo("op"))
                .willReturn(okJson("{\"id\":\"u1\",\"enabled\":true}")));
        assertThat(GA.getUser("u1", "op", d())).contains(Map.of("id", "u1", "enabled", true));
        WM.stubFor(get(urlPathEqualTo("/ur/users/u2")).willReturn(aResponse().withStatus(404)));
        assertThat(GA.getUser("u2", "op", d())).isEmpty();
        WM.stubFor(get(urlPathEqualTo("/ur/users/u3")).willReturn(aResponse().withStatus(500)));
        kind(() -> GA.getUser("u3", "op", d()), Kind.PERMANENT);
        WM.stubFor(get(urlPathEqualTo("/ur/users/u4")).willReturn(okJson("[]")));
        kind(() -> GA.getUser("u4", "op", d()), Kind.PERMANENT);
        WM.stubFor(put(urlPathEqualTo("/ur/users/u1")).willReturn(aResponse().withStatus(200)));
        GA.putUser("u1", Map.of("enabled", false), "op", d());
        WM.verify(putRequestedFor(urlPathEqualTo("/ur/users/u1"))
                .withHeader(GaNeighboursClient.OPERATOR_HEADER, equalTo("op"))
                .withRequestBody(equalToJson("{\"enabled\":false}")));
    }

    @Test
    void serviceTokens() {
        assertThat(TOKENS.token(ServiceTokens.PARTICIPANT_READ)).isEqualTo("svc");
        Jwt jwt = Jwt.withTokenValue("operator-token")
                .header("alg", "RS256")
                .subject("op")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .build();
        assertThat(TOKENS.exchange(jwt)).isEqualTo("svc");
        kind(() -> TOKENS.exchange("not a jwt"), Kind.PERMANENT);
        ServiceTokens broken = new ServiceTokens(url("/no-token"), "c", "s", "a");
        WM.stubFor(post("/no-token").willReturn(aResponse().withStatus(500)));
        kind(() -> broken.token(ServiceTokens.USER_DISABLE), Kind.TRANSIENT);
    }

    @Test
    void summaries() {
        String w = "w";
        assertThat(Summaries.activeContracts(
                        json("{\"agreements\":1,\"negotiations\":2,\"countedAt\":\"2026-01-01T00:00:00+01:00\"}"), w))
                .isEqualTo(3);
        for (String bad : List.of(
                "null",
                "[]",
                "{\"agreements\":1,\"negotiations\":2}",
                "{\"agreements\":1,\"negotiations\":2,\"countedAt\":\"x\",\"more\":1}",
                "{\"agreements\":1,\"other\":2,\"countedAt\":\"2026-01-01T00:00:00Z\"}",
                "{\"agreements\":1,\"negotiations\":2,\"countedAt\":5}",
                "{\"agreements\":1,\"negotiations\":2,\"countedAt\":\"yesterday\"}",
                "{\"agreements\":-1,\"negotiations\":2,\"countedAt\":\"2026-01-01T00:00:00Z\"}",
                "{\"agreements\":1.5,\"negotiations\":2,\"countedAt\":\"2026-01-01T00:00:00Z\"}",
                "{\"agreements\":\"1\",\"negotiations\":2,\"countedAt\":\"2026-01-01T00:00:00Z\"}",
                "{\"agreements\":99999999999,\"negotiations\":2,\"countedAt\":\"2026-01-01T00:00:00Z\"}")) {
            kind(() -> Summaries.activeContracts(json(bad), w), Kind.PERMANENT);
        }
        assertThat(Summaries.activeResourceDescriptions(
                        json("{\"participantId\":\"p\",\"active\":0,\"countedAt\":\"2026-01-01T00:00:00Z\"}"), w))
                .isZero();
        kind(() -> Summaries.activeResourceDescriptions(null, w), Kind.PERMANENT);
    }

    @Test
    void timeBoxAndHeaders() {
        TimeBox box = new TimeBox(EXECUTOR, Duration.ofMillis(100));
        kind(
                () -> box.call(Deadline.none(), "slow", () -> {
                    try {
                        Thread.sleep(2000);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    return 1;
                }),
                Kind.TRANSIENT);
        NeighbourException own = new NeighbourException(Kind.CONFLICT, 409, "own");
        assertThatThrownBy(() -> box.call(Deadline.none(), "w", () -> {
                    throw own;
                }))
                .isSameAs(own);
        kind(
                () -> box.call(Deadline.none(), "w", () -> {
                    throw new IllegalStateException("x");
                }),
                Kind.TRANSIENT);
        kind(() -> box.call(Deadline.in(Duration.ZERO), "w", () -> 1), Kind.TRANSIENT);
        Thread.currentThread().interrupt();
        kind(() -> box.call(Deadline.none(), "w", () -> 1), Kind.TRANSIENT);
        assertThat(Thread.interrupted()).isTrue();
        assertThat(box.call(Deadline.none(), "w", () -> 7)).isEqualTo(7);

        MDC.put("traceId", "0af7651916cd43dd8448eb211c80319c");
        assertThat(TraceHeaders.traceparent()).matches("00-0af7651916cd43dd8448eb211c80319c-[0-9a-f]{16}-01");
        MDC.clear();
        assertThat(TraceHeaders.traceparent()).matches("00-[0-9a-f]{32}-[0-9a-f]{16}-01");
        assertThat(TraceHeaders.correlationId()).isNull();
        assertThat(HttpJson.text(null, "x")).isNull();
        assertThat(HttpJson.text(json("{\"x\":null}"), "x")).isNull();
        assertThat(HttpJson.bearer("t")).isEqualTo("Bearer t");
        assertThat(HttpJson.malformed("w").status()).isEqualTo(200);
    }

    static JsonNode json(String text) {
        return HttpJson.JSON.readTree(text);
    }
}

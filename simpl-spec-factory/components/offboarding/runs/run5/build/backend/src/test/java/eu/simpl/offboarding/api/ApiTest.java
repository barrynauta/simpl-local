package eu.simpl.offboarding.api;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.patch;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import eu.simpl.offboarding.OffboardingApplication;
import eu.simpl.offboarding.jobs.Jobs;
import eu.simpl.offboarding.support.Json;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;

@Testcontainers
@SpringBootTest(classes = OffboardingApplication.class, webEnvironment = WebEnvironment.RANDOM_PORT)
class ApiTest {
  private static final String ISS = "http://issuer.test/realms/simpl";
  private static final String AUD = "offboarding-be";

  @Container
  static final PostgreSQLContainer PG = new PostgreSQLContainer("postgres:16-alpine");

  static WireMockServer wm;
  static RSAKey key;
  static int mgmtPort;
  static final HttpClient HTTP = HttpClient.newHttpClient();

  @org.springframework.boot.test.web.server.LocalServerPort
  int port;

  @Autowired
  Jobs jobs;

  @Autowired
  org.springframework.jdbc.core.JdbcTemplate jdbc;

  @BeforeAll
  static void startWireMock() throws Exception {
    key = new RSAKeyGenerator(2048).keyID("k1").generate();
    wm = new WireMockServer(WireMockConfiguration.options().dynamicPort());
    wm.start();
    wm.stubFor(get(urlPathEqualTo("/jwks")).willReturn(aResponse().withHeader("Content-Type", "application/json")
        .withBody(new JWKSet(key.toPublicJWK()).toString())));
    wm.stubFor(post(urlPathEqualTo("/token")).willReturn(aResponse().withHeader("Content-Type", "application/json")
        .withBody("{\"access_token\":\"svc-token\",\"expires_in\":300}")));
    try (ServerSocket s = new ServerSocket(0)) {
      mgmtPort = s.getLocalPort();
    }
  }

  @AfterAll
  static void stopWireMock() {
    wm.stop();
  }

  @DynamicPropertySource
  static void props(DynamicPropertyRegistry r) {
    String w = "http://localhost:" + wmPort();
    r.add("spring.datasource.url", PG::getJdbcUrl);
    r.add("spring.datasource.username", PG::getUsername);
    r.add("spring.datasource.password", PG::getPassword);
    r.add("OFFBOARDING_DB_OWNER_USER", PG::getUsername);
    r.add("OFFBOARDING_DB_OWNER_PASSWORD", PG::getPassword);
    r.add("OFFBOARDING_DATA_SPACE_NAME", () -> "Test Space");
    r.add("OFFBOARDING_AUTHORITY_NAME", () -> "Authority");
    r.add("OFFBOARDING_AUTHORITY_CONTACT", () -> "gov@example.eu");
    r.add("OFFBOARDING_JWT_ISSUER", () -> ISS);
    r.add("OFFBOARDING_JWK_SET_URI", () -> w + "/jwks");
    r.add("OFFBOARDING_TOKEN_URL", () -> w + "/token");
    r.add("OFFBOARDING_IDP_BASE_URL", () -> w + "/idp");
    r.add("OFFBOARDING_CATALOGUE_BASE_URL", () -> w + "/cat");
    r.add("OFFBOARDING_ONBOARDING_BASE_URL", () -> w + "/onb");
    r.add("OFFBOARDING_USERSROLES_BASE_URL", () -> w + "/ur");
    r.add("OFFBOARDING_RETRY_WAITS", () -> "PT0.05S");
    r.add("OFFBOARDING_BODY_LIMIT", () -> "2048");
    r.add("OFFBOARDING_MANAGEMENT_PORT", () -> String.valueOf(mgmtPort));
    r.add("OFFBOARDING_TEST_CLOCK", () -> "true");
    r.add("OFFBOARDING_DB_RETENTION_USER", PG::getUsername);
    r.add("OFFBOARDING_DB_RETENTION_PASSWORD", PG::getPassword);
    r.add("OFFBOARDING_KAFKA_BOOTSTRAP", () -> "localhost:1");
    r.add("OFFBOARDING_OUTBOX_RELAY_INTERVAL", () -> "PT1H");
    r.add("OFFBOARDING_EXPIRY_JOB_INTERVAL", () -> "PT1H");
    r.add("OFFBOARDING_RECOVERY_JOB_INTERVAL", () -> "PT1H");
    r.add("OFFBOARDING_RETENTION_JOB_INTERVAL", () -> "PT1H");
  }

  private static int wmPort() {
    try {
      if (wm == null) {
        startWireMock();
      }
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
    return wm.port();
  }

  // ---- helpers ----
  private static String token(String sub, boolean operator) throws Exception {
    JWTClaimsSet.Builder b = new JWTClaimsSet.Builder().issuer(ISS).audience(AUD).subject(sub)
        .expirationTime(Date.from(Instant.now().plusSeconds(600)));
    if (operator) {
      b.claim("realm_access", Map.of("roles", List.of("IATTR_M")));
    }
    SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("k1").build(), b.build());
    jwt.sign(new RSASSASigner(key));
    return jwt.serialize();
  }

  private HttpResponse<String> call(String method, String path, String token, String contentType, String body,
      String... extraHeaders) throws Exception {
    HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
        .timeout(Duration.ofSeconds(30));
    if (token != null) {
      b.header("Authorization", "Bearer " + token);
    }
    if (contentType != null) {
      b.header("Content-Type", contentType);
    }
    for (int i = 0; i + 1 < extraHeaders.length; i += 2) {
      b.header(extraHeaders[i], extraHeaders[i + 1]);
    }
    b.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
    return HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString());
  }

  private static HttpResponse<String> mgmt(String method, String path, String body) throws Exception {
    HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + mgmtPort + path));
    b.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
    return HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString());
  }

  private static void assertProblem(HttpResponse<String> r, int status, String suffix) {
    assertThat(r.statusCode()).isEqualTo(status);
    assertThat(r.headers().firstValue("Content-Type").orElse("")).startsWith("application/problem+json");
    JsonNode n = Json.parse(r.body());
    assertThat(n.propertyNames()).containsExactlyInAnyOrder("type", "title", "status", "detail", "instance");
    assertThat(n.get("type").asString()).isEqualTo("urn:problem-type:simpl:offboarding:" + suffix);
    assertThat(n.get("status").asInt()).isEqualTo(status);
    assertThat(r.headers().firstValue("X-Correlation-Id")).isPresent();
  }

  private static final String REASON = "{\"reason\":\"The organisation left the data space\"}";

  private static void participant(UUID id, String status, String roles, boolean authority, String email) {
    String body = "{\"id\":\"" + id + "\",\"organization\":\"Acme\\r\\nCorp\",\"status\":\"" + status
        + "\",\"participantRoles\":" + roles + ",\"isAuthority\":" + authority
        + (email == null ? "" : ",\"applicantEmail\":\"" + email + "\"") + "}";
    wm.stubFor(get(urlPathEqualTo("/idp/participants/" + id)).willReturn(aResponse()
        .withHeader("Content-Type", "application/json").withBody(body)));
  }

  private static void quietNeighbours(UUID id) {
    wm.stubFor(put(urlPathEqualTo("/idp/participants/" + id + "/status")).willReturn(aResponse().withStatus(200)));
    wm.stubFor(get(urlPathMatching("/idp/participants/" + id + "/credentials")).willReturn(aResponse()
        .withHeader("Content-Type", "application/json").withBody("{\"items\":[]}")));
    wm.stubFor(get(urlPathEqualTo("/onb/participants/" + id + "/tier1Users")).willReturn(aResponse()
        .withHeader("Content-Type", "application/json").withBody("{\"userIds\":[\"u1\",\"u2\"]}")));
  }

  /** The participant holds one VALID credential c-PID, which the revocation walks through. */
  private static void credentialed(UUID id) {
    String c = "c-" + id;
    wm.stubFor(get(urlPathEqualTo("/idp/participants/" + id + "/credentials")).withQueryParam("status", equalTo("VALID"))
        .willReturn(aResponse().withHeader("Content-Type", "application/json")
            .withBody("{\"items\":[{\"credentialId\":\"" + c + "\",\"status\":\"VALID\"}]}")));
    wm.stubFor(get(urlPathEqualTo("/idp/credentials/" + c)).willReturn(aResponse()
        .withHeader("Content-Type", "application/json").withBody("{\"status\":\"VALID\"}")));
    wm.stubFor(patch(urlPathEqualTo("/idp/credentials/" + c)).willReturn(aResponse().withStatus(200)));
  }

  // ---- gate order ----
  @Test
  void gateRefusals() throws Exception {
    String op = token("alice", true);
    String plain = token("bob", false);
    String pid = UUID.randomUUID().toString();
    String base = "/v1/participants/" + pid;

    assertProblem(call("POST", base + "/offboardings", null, "application/json", REASON), 401,
        "authenticationRequired");
    assertProblem(call("POST", base + "/offboardings", "garbage", "application/json", REASON), 401,
        "authenticationRequired");
    assertProblem(call("POST", base + "/offboardings", plain, "application/json", REASON), 403, "accessDenied");
    assertProblem(call("GET", "/v1/unknown", op, null, null), 404, "resourceNotFound");
    assertProblem(call("GET", "/v1/participants/" + pid + "/nothing", op, null, null), 404, "resourceNotFound");

    HttpResponse<String> m = call("GET", base + "/offboardings", op, null, null);
    assertProblem(m, 405, "methodNotAllowed");
    assertThat(m.headers().firstValue("Allow")).contains("POST");
    assertThat(call("DELETE", base + "/forcedOffboardingRequests", op, null, null).headers().firstValue("Allow"))
        .contains("GET, POST");

    assertProblem(call("POST", base + "/offboardings", op, "text/plain", REASON), 415, "unsupportedMediaType");
    assertProblem(call("POST", base + "/offboardings", op, "application/json", "{\"reason\":\"" + "x".repeat(4000)
        + "\"}"), 413, "payloadTooLarge");
    assertProblem(call("POST", base + "/offboardings", op, "application/json", REASON, "Accept", "text/html"), 406,
        "notAcceptable");
    assertProblem(call("POST", "/v1/participants/not-a-uuid/offboardings", op, "application/json", REASON), 400,
        "invalidInput");
    assertProblem(call("POST", base + "/offboardings", op, "application/json", "{\"reason\":\"short\"}"), 400,
        "invalidInput");
    assertProblem(call("POST", base + "/offboardings", op, "application/json", "{nope"), 400, "invalidInput");
    assertProblem(call("POST", base + "/offboardings", op, "application/json", null), 400, "invalidInput");
    assertProblem(call("GET", base + "/forcedOffboardingRequests?states=BOGUS", op, null, null), 400, "invalidInput");
    assertProblem(call("GET", base + "/offboardings/xyz", op, null, null), 400, "invalidInput");
    assertThat(call("GET", base + "/offboardings", op, null, null, "X-Correlation-Id", "abc-123").headers()
        .firstValue("X-Correlation-Id")).contains("abc-123");
  }

  @Test
  void openApiDocumentAndManagementEndpoints() throws Exception {
    HttpResponse<String> doc = call("GET", "/v1/openapi.yaml", null, null, null);
    assertThat(doc.statusCode()).isEqualTo(200);
    assertThat(doc.body()).contains("openapi");
    assertThat(mgmt("GET", "/health/liveness", null).statusCode()).isEqualTo(200);
    assertThat(mgmt("GET", "/health/readiness", null).statusCode()).isEqualTo(200);
    assertThat(mgmt("GET", "/metrics", null).body()).contains("http_server_requests");
    assertThat(mgmt("PUT", "/test/clock", "{\"instant\":\"2031-01-01T00:00:00Z\"}").statusCode()).isEqualTo(200);
    assertThat(mgmt("GET", "/test/clock", null).body()).contains("2031-01-01");
    assertThat(mgmt("PUT", "/test/clock", "garbage").statusCode()).isEqualTo(400);
    assertThat(mgmt("POST", "/test/clock", null).statusCode()).isEqualTo(405);
    assertThat(mgmt("DELETE", "/test/clock", null).statusCode()).isEqualTo(200);
  }

  // ---- participant reads ----
  @Test
  void unknownParticipantIs404AndIdpOutageIs503() throws Exception {
    String op = token("alice", true);
    UUID unknown = UUID.randomUUID();
    wm.stubFor(get(urlPathEqualTo("/idp/participants/" + unknown)).willReturn(aResponse().withStatus(404)));
    assertProblem(call("POST", "/v1/participants/" + unknown + "/offboardings", op, "application/json", REASON), 404,
        "resourceNotFound");
    UUID down = UUID.randomUUID();
    wm.stubFor(get(urlPathEqualTo("/idp/participants/" + down)).willReturn(aResponse().withStatus(500)));
    assertProblem(call("POST", "/v1/participants/" + down + "/offboardings", op, "application/json", REASON), 503,
        "dependencyUnavailable");
    assertProblem(call("GET", "/v1/participants/" + unknown + "/forcedOffboardingRequests", op, null, null), 404,
        "resourceNotFound");
  }

  @Test
  void invalidParticipantStates() throws Exception {
    String op = token("alice", true);
    UUID done = UUID.randomUUID();
    participant(done, "OFFBOARDED", "[\"CONSUMER\"]", false, null);
    assertProblem(call("POST", "/v1/participants/" + done + "/offboardings", op, "application/json", REASON), 409,
        "invalidState");
    UUID authority = UUID.randomUUID();
    participant(authority, "ACTIVE", "[\"CONSUMER\"]", true, null);
    assertProblem(call("POST", "/v1/participants/" + authority + "/offboardings", op, "application/json", REASON),
        409, "invalidState");
    assertProblem(call("POST", "/v1/participants/" + authority + "/forcedOffboardingRequests", op, "application/json",
        REASON), 409, "invalidState");
    assertProblem(call("GET", "/v1/participants/" + authority + "/offboardings/" + UUID.randomUUID(), op, null, null),
        404, "resourceNotFound");
  }

  // ---- happy path: consumer without agents ----
  @Test
  void completedOffboardingWithEmail() throws Exception {
    String op = token("alice", true);
    UUID pid = UUID.randomUUID();
    participant(pid, "ACTIVE", "[\"CONSUMER\"]", false, "contact@acme.example");
    quietNeighbours(pid);
    wm.stubFor(get(urlPathEqualTo("/ur/users/u1")).willReturn(aResponse().withHeader("Content-Type", "application/json")
        .withBody("{\"id\":\"u1\",\"enabled\":true,\"password\":\"x\"}")));
    wm.stubFor(put(urlPathEqualTo("/ur/users/u1")).willReturn(aResponse().withStatus(204)));
    wm.stubFor(get(urlPathEqualTo("/ur/users/u2")).willReturn(aResponse().withStatus(404)));

    HttpResponse<String> r = call("POST", "/v1/participants/" + pid + "/offboardings", op, "application/json", REASON);
    assertThat(r.statusCode()).isEqualTo(201);
    JsonNode n = Json.parse(r.body());
    assertThat(n.get("result").asString()).isEqualTo("COMPLETED");
    assertThat(n.toString()).contains("u1");
    String location = r.headers().firstValue("Location").orElseThrow();
    assertThat(location).startsWith("/v1/participants/" + pid + "/offboardings/");

    HttpResponse<String> got = call("GET", location, op, null, null);
    assertThat(got.statusCode()).isEqualTo(200);
    assertThat(Json.parse(got.body()).get("result").asString()).isEqualTo("COMPLETED");
    // the participant was told to be OFFBOARDED: the same call now says already offboarded
    participant(pid, "OFFBOARDED", "[\"CONSUMER\"]", false, "contact@acme.example");
    assertProblem(call("POST", "/v1/participants/" + pid + "/offboardings", op, "application/json", REASON), 409,
        "invalidState");
  }

  @Test
  void interruptedWhenAccountsCannotBeDisabled() throws Exception {
    String op = token("alice", true);
    UUID pid = UUID.randomUUID();
    participant(pid, "ACTIVE", "[\"CONSUMER\"]", false, null);
    quietNeighbours(pid);
    wm.stubFor(get(urlPathEqualTo("/ur/users/u1")).willReturn(aResponse().withStatus(500)));
    wm.stubFor(get(urlPathEqualTo("/ur/users/u2")).willReturn(aResponse().withStatus(404)));
    HttpResponse<String> r = call("POST", "/v1/participants/" + pid + "/offboardings", op, "application/json", REASON);
    assertThat(r.statusCode()).isEqualTo(201);
    assertThat(Json.parse(r.body()).get("result").asString()).isEqualTo("INTERRUPTED");
  }

  // ---- stopped, forced, four eyes ----
  @Test
  void stoppedByActiveResourceDescriptions() throws Exception {
    String op = token("alice", true);
    UUID pid = UUID.randomUUID();
    participant(pid, "ACTIVE", "[\"PROVIDER\"]", false, null);
    quietNeighbours(pid);
    credentialed(pid);
    wm.stubFor(get(urlPathEqualTo("/cat/participants/" + pid + "/activeResourceDescriptionSummary")).willReturn(
        aResponse().withHeader("Content-Type", "application/json").withBody("{\"participantId\":\"" + pid
            + "\",\"active\":3,\"countedAt\":\"2026-12-07T10:00:00Z\"}")));
    HttpResponse<String> r = call("POST", "/v1/participants/" + pid + "/offboardings", op, "application/json", REASON);
    assertThat(r.statusCode()).isEqualTo(201);
    JsonNode n = Json.parse(r.body());
    assertThat(n.get("result").asString()).isEqualTo("STOPPED");
    assertThat(r.body()).contains("\"activeCount\":3");
    // failed checks cannot be forced
    assertProblem(call("POST", "/v1/participants/" + pid + "/forcedOffboardingRequests", op, "application/json",
        REASON), 409, "invalidState");
  }

  @Test
  void forcedRequestFourEyesFlow() throws Exception {
    String alice = token("alice", true);
    String bob = token("bob", true);
    UUID pid = UUID.randomUUID();
    participant(pid, "ACTIVE", "[\"PROVIDER\"]", false, "a@acme.example");
    quietNeighbours(pid);
    credentialed(pid);
    String cat = "/cat/participants/" + pid + "/activeResourceDescriptionSummary";
    wm.stubFor(get(urlPathEqualTo(cat)).willReturn(aResponse().withStatus(500)));
    String fp = "/v1/participants/" + pid + "/forcedOffboardingRequests";

    // no attempt yet: nothing to force
    assertProblem(call("POST", fp, alice, "application/json", REASON), 409, "invalidState");
    HttpResponse<String> stopped = call("POST", "/v1/participants/" + pid + "/offboardings", alice,
        "application/json", REASON);
    assertThat(Json.parse(stopped.body()).get("result").asString()).isEqualTo("STOPPED");

    HttpResponse<String> created = call("POST", fp, alice, "application/json", REASON);
    assertThat(created.statusCode()).isEqualTo(201);
    JsonNode req = Json.parse(created.body());
    assertThat(req.get("state").asString()).isEqualTo("PENDING");
    String rid = req.get("id").asString();
    assertProblem(call("POST", fp, bob, "application/json", REASON), 409, "resourceInUse");

    HttpResponse<String> list = call("GET", fp + "?states=PENDING", alice, null, null);
    assertThat(list.statusCode()).isEqualTo(200);
    assertThat(Json.parse(list.body()).get("items")).hasSize(1);
    assertThat(Json.parse(call("GET", fp + "?states=CANCELLED", alice, null, null).body()).get("items")).isEmpty();

    assertProblem(call("POST", fp + "/" + rid + "/confirmation", alice, null, null), 409, "sameOperator");
    assertProblem(call("POST", fp + "/" + UUID.randomUUID() + "/confirmation", bob, null, null), 404,
        "resourceNotFound");

    // cancel and ask again
    HttpResponse<String> cancelled = call("POST", fp + "/" + rid + "/cancellation", bob, null, null);
    assertThat(cancelled.statusCode()).isEqualTo(200);
    assertThat(Json.parse(cancelled.body()).get("state").asString()).isEqualTo("CANCELLED");
    assertProblem(call("POST", fp + "/" + rid + "/cancellation", bob, null, null), 409, "invalidState");
    assertProblem(call("POST", fp + "/" + rid + "/confirmation", bob, null, null), 409, "invalidState");

    HttpResponse<String> again = call("POST", fp, alice, "application/json", REASON);
    assertThat(again.statusCode()).isEqualTo(201);
    String rid2 = Json.parse(again.body()).get("id").asString();

    // the second operator confirms; the checks still cannot be performed, so the request is forced
    HttpResponse<String> forced = call("POST", fp + "/" + rid2 + "/confirmation", bob, null, null);
    assertThat(forced.statusCode()).isEqualTo(201);
    JsonNode f = Json.parse(forced.body());
    assertThat(f.get("result").asString()).isEqualTo("FORCED");
    assertThat(Json.parse(call("GET", fp + "?states=CONFIRMED", alice, null, null).body()).get("items")).hasSize(1);
  }

  @Test
  void confirmationStoppedWhenChecksNowFail() throws Exception {
    String alice = token("alice", true);
    String bob = token("bob", true);
    UUID pid = UUID.randomUUID();
    participant(pid, "ACTIVE", "[\"PROVIDER\"]", false, null);
    quietNeighbours(pid);
    credentialed(pid);
    String cat = "/cat/participants/" + pid + "/activeResourceDescriptionSummary";
    wm.stubFor(get(urlPathEqualTo(cat)).willReturn(aResponse().withStatus(500)));
    String fp = "/v1/participants/" + pid + "/forcedOffboardingRequests";
    call("POST", "/v1/participants/" + pid + "/offboardings", alice, "application/json", REASON);
    String rid = Json.parse(call("POST", fp, alice, "application/json", REASON).body()).get("id").asString();
    wm.stubFor(get(urlPathEqualTo(cat)).willReturn(aResponse().withHeader("Content-Type", "application/json")
        .withBody("{\"participantId\":\"" + pid + "\",\"active\":1,\"countedAt\":\"2026-12-07T10:00:00Z\"}")));
    HttpResponse<String> r = call("POST", fp + "/" + rid + "/confirmation", bob, null, null);
    assertThat(r.statusCode()).isEqualTo(201);
    assertThat(Json.parse(r.body()).get("result").asString()).isEqualTo("STOPPED");
  }

  private UUID openAttempt(UUID pid, boolean withMail) {
    UUID id = UUID.randomUUID();
    jdbc.update("INSERT INTO attempt_start (id, participant_id, requested_by, requested_at, reason, checks, "
        + "created_at) VALUES (?,?,?,now(),?,'[]'::jsonb, now() - interval '1 hour')", id, pid, "alice",
        "a long enough reason for the attempt");
    if (withMail) {
      jdbc.update("INSERT INTO outbox (id, attempt_id, participant_id, state, recipient, organization, event_id) "
          + "VALUES (?,?,?,'HELD','x@acme.example','Acme',?)", UUID.randomUUID(), id, pid, UUID.randomUUID());
    }
    return id;
  }

  private static void statusIs(UUID pid, String status) {
    wm.stubFor(get(urlPathEqualTo("/idp/participants/" + pid + "/status")).willReturn(aResponse()
        .withHeader("Content-Type", "application/json").withBody("{\"status\":\"" + status + "\"}")));
  }

  @Test
  void recoveryClosesOpenAttempts() {
    UUID active = UUID.randomUUID();
    UUID offboarded = UUID.randomUUID();
    UUID offboarding = UUID.randomUUID();
    UUID unreadable = UUID.randomUUID();
    UUID a = openAttempt(active, true);
    UUID b = openAttempt(offboarded, true);
    UUID c = openAttempt(offboarding, false);
    UUID d = openAttempt(unreadable, false);
    statusIs(active, "ACTIVE");
    statusIs(offboarded, "OFFBOARDED");
    statusIs(offboarding, "OFFBOARDING");
    wm.stubFor(get(urlPathEqualTo("/idp/participants/" + unreadable + "/status")).willReturn(aResponse()
        .withStatus(500)));
    jobs.recovery();
    assertThat(jdbc.queryForObject("SELECT result FROM attempt_end WHERE attempt_id = ?", String.class, a))
        .isEqualTo("VOID");
    assertThat(jdbc.queryForObject("SELECT result FROM attempt_end WHERE attempt_id = ?", String.class, b))
        .isEqualTo("COMPLETED");
    assertThat(jdbc.queryForObject("SELECT state FROM outbox WHERE attempt_id = ?", String.class, b))
        .isEqualTo("QUEUED");
    assertThat(jdbc.queryForObject("SELECT result FROM attempt_end WHERE attempt_id = ?", String.class, c))
        .isEqualTo("INTERRUPTED");
    assertThat(jdbc.queryForObject("SELECT count(*) FROM attempt_end WHERE attempt_id = ?", Integer.class, d))
        .isZero();
  }

  @Test
  void relayKeepsMailQueuedWhileKafkaIsDown() {
    UUID pid = UUID.randomUUID();
    UUID id = openAttempt(pid, true);
    jdbc.update("INSERT INTO attempt_end (attempt_id, participant_id, finished_at, result) VALUES (?,?,now(),'COMPLETED')",
        id, pid);
    jdbc.update("UPDATE outbox SET state='QUEUED', subject='s', body='b', released_at=now(), "
        + "correlation_id='c1', traceparent='00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-01' "
        + "WHERE attempt_id = ?", id);
    jobs.relay();
    assertThat(jdbc.queryForObject("SELECT state FROM outbox WHERE attempt_id = ?", String.class, id))
        .isEqualTo("QUEUED");
  }

  @Test
  void retentionPurgesThroughTheFunction() {
    jobs.retention();
    assertThat(mgmtBody("/metrics")).contains("offboarding_job_runs");
  }

  private static String mgmtBody(String path) {
    try {
      return mgmt("GET", path, null).body();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  @Test
  void tomcatLevelErrorsAreProblems() throws Exception {
    try (java.net.Socket s = new java.net.Socket("localhost", port)) {
      s.setSoTimeout(10000);
      s.getOutputStream().write(("GET /v1/participants/%zz HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n")
          .getBytes());
      s.getOutputStream().flush();
      String answer = new String(s.getInputStream().readAllBytes());
      assertThat(answer).startsWith("HTTP/1.1 400");
      assertThat(answer).contains("application/problem+json").contains("urn:problem-type:simpl:offboarding:invalidInput");
    }
  }

  @Test
  void jobsRunWithoutError() throws Exception {
    jobs.expiry();
    jobs.recovery();
    jobs.retention();
    assertThat(mgmt("GET", "/metrics", null).body()).contains("offboarding_job_runs");
  }
}

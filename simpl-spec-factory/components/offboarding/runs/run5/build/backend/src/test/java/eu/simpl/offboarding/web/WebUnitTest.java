package eu.simpl.offboarding.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.simpl.offboarding.support.Json;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.JsonNode;

class WebUnitTest {
  private static byte[] b(String s) {
    return s.getBytes(StandardCharsets.UTF_8);
  }

  private static ProblemType typeOf(Runnable r) {
    try {
      r.run();
    } catch (ApiException e) {
      return e.type;
    }
    return null;
  }

  // ---- Inputs ----
  @Test
  void uuidParsing() {
    UUID u = UUID.randomUUID();
    assertThat(Inputs.uuid(u.toString().toUpperCase(), "x")).isEqualTo(u);
    assertThat(typeOf(() -> Inputs.uuid("nope", "x"))).isEqualTo(ProblemType.INVALID_INPUT);
    assertThat(typeOf(() -> Inputs.uuid("%zz", "x"))).isEqualTo(ProblemType.INVALID_INPUT);
    assertThatThrownBy(() -> Inputs.uuid("1", "participantId")).hasMessageContaining("participantId");
  }

  @Test
  void queryParsing() {
    assertThat(Inputs.query(null)).isEmpty();
    assertThat(Inputs.query("")).isEmpty();
    Map<String, List<String>> q = Inputs.query("states=PENDING&states=EXPIRED&&flag&sp=a+b%20c&u=%C3%A9");
    assertThat(q.get("states")).containsExactly("PENDING", "EXPIRED");
    assertThat(q.get("flag")).containsExactly("");
    assertThat(q.get("sp")).containsExactly("a b c");
    assertThat(q.get("u")).containsExactly("é");
    assertThat(typeOf(() -> Inputs.query("a=%"))).isEqualTo(ProblemType.INVALID_INPUT);
    assertThat(typeOf(() -> Inputs.query("a=%zz1"))).isEqualTo(ProblemType.INVALID_INPUT);
    assertThat(typeOf(() -> Inputs.query("a=%FF%FF"))).isEqualTo(ProblemType.INVALID_INPUT);
    assertThat(typeOf(() -> Inputs.query("=x"))).isEqualTo(ProblemType.INVALID_INPUT);
  }

  @Test
  void decodeHandlesRawNonAsciiAndPlus() {
    assertThat(Inputs.decode("café+x", false)).isEqualTo("café+x");
    assertThat(Inputs.decode("a+b", true)).isEqualTo("a b");
  }

  @Test
  void contentTypeAndAccept() {
    assertThat(Inputs.isJson("application/json")).isTrue();
    assertThat(Inputs.isJson("Application/JSON; charset=utf-8")).isTrue();
    assertThat(Inputs.isJson("text/plain")).isFalse();
    assertThat(Inputs.isJson("application/problem+json")).isFalse();
    assertThat(Inputs.isJson(null)).isFalse();
    assertThat(Inputs.isJson("///")).isFalse();
    assertThat(Inputs.acceptable(null)).isTrue();
    assertThat(Inputs.acceptable(" ")).isTrue();
    assertThat(Inputs.acceptable("*/*")).isTrue();
    assertThat(Inputs.acceptable("application/json")).isTrue();
    assertThat(Inputs.acceptable("application/problem+json")).isTrue();
    assertThat(Inputs.acceptable("text/html")).isFalse();
    assertThat(Inputs.acceptable("application/json;q=0")).isFalse();
    assertThat(Inputs.acceptable("garbage//")).isFalse();
  }

  @Test
  void reasonBodyValidation() {
    String ok = "{\"reason\":\"" + "r".repeat(25) + "\"}";
    assertThat(Inputs.reason(b(ok))).isEqualTo("r".repeat(25));
    assertThat(typeOf(() -> Inputs.reason(null))).isEqualTo(ProblemType.INVALID_INPUT);
    assertThat(typeOf(() -> Inputs.reason(new byte[0]))).isEqualTo(ProblemType.INVALID_INPUT);
    assertThat(typeOf(() -> Inputs.reason(b("{bad")))).isEqualTo(ProblemType.INVALID_INPUT);
    assertThat(typeOf(() -> Inputs.reason(new byte[] {(byte) 0xFF, (byte) 0xFE}))).isEqualTo(ProblemType.INVALID_INPUT);
    assertThat(typeOf(() -> Inputs.reason(b("[]")))).isEqualTo(ProblemType.INVALID_INPUT);
    assertThat(typeOf(() -> Inputs.reason(b("{\"reason\":1}")))).isEqualTo(ProblemType.INVALID_INPUT);
    assertThat(typeOf(() -> Inputs.reason(b("{}")))).isEqualTo(ProblemType.INVALID_INPUT);
    assertThat(typeOf(() -> Inputs.reason(b("{\"reason\":\"short\"}")))).isEqualTo(ProblemType.INVALID_INPUT);
    assertThat(typeOf(() -> Inputs.reason(b("{\"reason\":\"" + "r".repeat(25) + "\",\"reason\":\"x\"}"))))
        .isEqualTo(ProblemType.INVALID_INPUT);
    assertThatThrownBy(() -> Inputs.reason(b("{\"reason\":\"" + "r".repeat(25) + "\",\"extra\":1}")))
        .hasMessageContaining("'extra' is not allowed");
    assertThat(Inputs.EmailSafe.cut("a\u0001b")).isEqualTo("ab");
    assertThat(Inputs.EmailSafe.cut("x".repeat(100))).hasSize(64);
  }

  // ---- Routes ----
  @Test
  void routes() {
    assertThat(Routes.match(null)).isNull();
    assertThat(Routes.match("/v2/participants/a/offboardings")).isNull();
    assertThat(Routes.match("/v1/participants/a//x")).isNull();
    assertThat(Routes.match("/v1/participants/a")).isNull();
    assertThat(Routes.match("/v1/participants/a/other")).isNull();
    Routes.Match m = Routes.match("/v1/participants/p/offboardings");
    assertThat(m.allow()).isEqualTo("POST");
    assertThat(m.operation("POST")).isEqualTo("offboardParticipant");
    assertThat(m.operation("GET")).isNull();
    assertThat(Routes.match("/v1/participants/p/offboardings/o").operation("GET")).isEqualTo("getOffboarding");
    assertThat(Routes.match("/v1/participants/p/offboardings/o").params()).containsExactly("p", "o");
    Routes.Match f = Routes.match("/v1/participants/p/forcedOffboardingRequests");
    assertThat(f.allow()).isEqualTo("GET, POST");
    assertThat(f.operation("GET")).isEqualTo("listForcedOffboardingRequests");
    assertThat(f.operation("POST")).isEqualTo("createForcedOffboardingRequest");
    assertThat(Routes.match("/v1/participants/p/forcedOffboardingRequests/r/confirmation").operation("POST"))
        .isEqualTo("confirmForcedOffboardingRequest");
    assertThat(Routes.match("/v1/participants/p/forcedOffboardingRequests/r/cancellation").operation("POST"))
        .isEqualTo("cancelForcedOffboardingRequest");
    assertThat(Routes.match("/v1/participants/p/forcedOffboardingRequests/r/other")).isNull();
    assertThat(Routes.hasBody("offboardParticipant")).isTrue();
    assertThat(Routes.hasBody("createForcedOffboardingRequest")).isTrue();
    assertThat(Routes.hasBody("getOffboarding")).isFalse();
  }

  // ---- Problems / ProblemType ----
  @Test
  void problemBodyHasExactlyFiveMembers() {
    JsonNode n = Json.parse(Problems.body(ProblemType.ACCESS_DENIED, "no"));
    assertThat(n.propertyNames()).containsExactlyInAnyOrder("type", "title", "status", "detail", "instance");
    assertThat(n.get("type").asString()).isEqualTo("urn:problem-type:simpl:offboarding:accessDenied");
    assertThat(n.get("status").asInt()).isEqualTo(403);
    assertThat(n.get("instance").asString()).startsWith("urn:uuid:");
    assertThat(Json.parse(Problems.body(ProblemType.INTERNAL_ERROR, null)).get("detail").asString())
        .isEqualTo("Internal error");
    assertThat(Json.parse(Problems.body(ProblemType.INVALID_INPUT, "x".repeat(2000))).get("detail").asString())
        .hasSize(1000);
  }

  @Test
  void problemWriteSetsStatusAllowAndMediaType() throws Exception {
    MockHttpServletResponse res = new MockHttpServletResponse();
    Problems.write(res, new ApiException(ProblemType.METHOD_NOT_ALLOWED, "d", "GET, POST"));
    assertThat(res.getStatus()).isEqualTo(405);
    assertThat(res.getHeader("Allow")).isEqualTo("GET, POST");
    assertThat(res.getContentType()).startsWith("application/problem+json");
    MockHttpServletResponse res2 = new MockHttpServletResponse();
    Problems.write(res2, new ApiException(ProblemType.RESOURCE_NOT_FOUND, "d"));
    assertThat(res2.getHeader("Allow")).isNull();
    assertThat(res2.getStatus()).isEqualTo(404);
  }

  @Test
  void everyProblemTypeHasUriAndStatus() {
    for (ProblemType t : ProblemType.values()) {
      assertThat(t.uri()).isEqualTo(ProblemType.PREFIX + t.suffix);
      assertThat(t.status).isBetween(400, 599);
      assertThat(t.title).isNotBlank();
    }
  }

  @Test
  void apiGateStatesFilter() {
    assertThat(ApiGate.states(Map.of())).isEmpty();
    assertThat(ApiGate.states(Map.of("states", List.of("PENDING", "EXPIRED")))).containsExactly("PENDING", "EXPIRED");
    assertThat(typeOf(() -> ApiGate.states(Map.of("states", List.of("PENDING", "PENDING")))))
        .isEqualTo(ProblemType.INVALID_INPUT);
    assertThat(typeOf(() -> ApiGate.states(Map.of("states", List.of("BOGUS"))))).isEqualTo(ProblemType.INVALID_INPUT);
  }
}

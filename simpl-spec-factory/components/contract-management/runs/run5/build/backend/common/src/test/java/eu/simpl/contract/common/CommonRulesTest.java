package eu.simpl.contract.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import tools.jackson.databind.json.JsonMapper;

/** Input rules shared by both services: JSON fields, text, paging, correlation, API keys (D28 to D31). */
class CommonRulesTest {

    static final JsonMapper MAPPER = JsonMapper.builder().build();

    enum Colour {
        RED
    }

    static JsonInput in(String json) {
        return JsonInput.parse(MAPPER, json.getBytes(StandardCharsets.UTF_8), true);
    }

    static ApiException problem(Runnable r) {
        try {
            r.run();
        } catch (ApiException e) {
            return e;
        }
        throw new AssertionError("no ApiException");
    }

    @AfterEach
    void clear() {
        MDC.clear();
    }

    @Test
    void bodyParsing() {
        assertThat(problem(() -> JsonInput.parse(MAPPER, null, true)).code()).isEqualTo(ErrorCode.BAD_REQUEST);
        assertThat(JsonInput.parse(MAPPER, new byte[0], false).node().isEmpty()).isTrue();
        assertThat(problem(() -> in("{x")).violations().get(0).message()).isEqualTo("is not valid JSON");
        assertThat(problem(() -> in("[]")).violations().get(0).message()).isEqualTo("must be a JSON object");
    }

    @Test
    void fieldRules() {
        JsonInput in = in("{\"a\":\"x\",\"n\":3,\"long\":\"abcdef\",\"bad\":\"x y\",\"c\":\"RED\",\"d\":\"2026-01-01T00:00:00Z\","
                + "\"e\":\"GREEN\",\"f\":\"yesterday\",\"t\":\"a\\u0001b\",\"blank\":\"  \",\"z\":null}");
        assertThat(in.string("a", true, TextRules.ID, 10)).isEqualTo("x");
        assertThat(in.string("missing", false, null, 10)).isNull();
        assertThat(in.hasViolations()).isFalse();
        assertThat(in.string("z", false, null, 10)).isNull();
        assertThat(in.hasViolations()).isFalse();
        assertThat(in.string("n", true, null, 10)).isNull();
        assertThat(in.string("long", true, null, 5)).isNull();
        assertThat(in.string("long", true, null, 6)).isEqualTo("abcdef");
        assertThat(in.string("bad", true, TextRules.ID, 10)).isNull();
        assertThat(in.enumValue("c", true, Colour.class)).isEqualTo(Colour.RED);
        assertThat(in.enumValue("e", true, Colour.class)).isNull();
        assertThat(in.enumValue("none", false, Colour.class)).isNull();
        assertThat(in.dateTime("d", true)).isEqualTo(Instant.parse("2026-01-01T00:00:00Z"));
        assertThat(in.dateTime("f", true)).isNull();
        assertThat(in.dateTime("none", false)).isNull();
        assertThat(in.text("t", true, 10)).isNull();
        assertThat(in.text("blank", true, 10)).isNull();
        assertThat(in.text("a", true, 10)).isEqualTo("x");
        assertThat(in.text("none", false, 10)).isNull();
        in.string("required", true, null, 3);
        in.allowOnly(Set.of("a"));
        ApiException e = problem(in::done);
        assertThat(e.violations()).extracting(FieldViolation::field)
                .contains("n", "long", "bad", "e", "f", "t", "blank", "required", "c");
        JsonInput ok = in("{\"a\":\"x\"}").allowOnly(Set.of("a"));
        ok.done();
        ok.addViolation("a", "custom");
        assertThat(ok.hasViolations()).isTrue();
    }

    @Test
    void textRules() {
        assertThat(TextRules.sha256Hex("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assertThat(TextRules.isAllowedHtml("<table><tr><td colspan=\"2\">x</td></tr></table>")).isTrue();
        assertThat(TextRules.isAllowedHtml("<p onclick=\"x\">x</p>")).isFalse();
        assertThat(TextRules.isAllowedHtml("<img src=x>")).isFalse();
        assertThat(TextRules.plainTextProblem("line\nnext")).isNull();
        assertThat(TextRules.plainTextProblem("tab\tx")).isNotNull();
        assertThat(TextRules.plainTextProblem(" ")).isNotNull();
        assertThat(TextRules.PARTICIPANT_ID.matcher("did:web:a.b").matches()).isTrue();
        assertThat(TextRules.ID.matcher("did:web:a.b").matches()).isFalse();
        JsonInput in = in("{}");
        TextRules.checkOffer(in, "<p>x</p>", TextRules.sha256Hex("<p>x</p>"));
        assertThat(in.hasViolations()).isFalse();
        TextRules.checkOffer(in, null, null);
        assertThat(in.hasViolations()).isFalse();
        TextRules.checkOffer(in, "<p>x</p>", "0".repeat(64));
        assertThat(in.hasViolations()).isTrue();
        JsonInput html = in("{}");
        TextRules.checkOffer(html, "<script>x</script>", TextRules.sha256Hex("<script>x</script>"));
        assertThat(html.hasViolations()).isTrue();
    }

    @Test
    void paging() {
        Paging p = Paging.from(Map.of(), Set.of("page", "size"));
        assertThat(p.page()).isZero();
        assertThat(p.size()).isEqualTo(20);
        assertThat(p.offset()).isZero();
        Paging q = Paging.from(Map.of("page", new String[] {"3"}, "size", new String[] {"100"}), Set.of("page", "size"));
        assertThat(q.offset()).isEqualTo(300);
        for (Map<String, String[]> bad : java.util.List.<Map<String, String[]>>of(
                Map.of("size", new String[] {"0"}),
                Map.of("size", new String[] {"101"}),
                Map.of("page", new String[] {"-1"}),
                Map.of("page", new String[] {"x"}),
                Map.of("page", new String[] {"1", "2"}),
                Map.of("other", new String[] {"1"}))) {
            assertThat(problem(() -> Paging.from(bad, Set.of("page", "size"))).code()).isEqualTo(ErrorCode.BAD_REQUEST);
        }
        assertThat(Paging.single(Map.of("a", new String[] {"x"}), "a")).isEqualTo("x");
        assertThat(Paging.single(Map.of("a", new String[0]), "a")).isNull();
        assertThat(Paging.single(Map.of(), "a")).isNull();
    }

    @Test
    void correlationAndMdc() throws Exception {
        assertThat(Correlation.accept("abc-1")).isEqualTo("abc-1");
        assertThat(Correlation.accept("bad id")).hasSize(36);
        assertThat(Correlation.accept(null)).hasSize(36);
        assertThat(Correlation.accept("a".repeat(65))).hasSize(36);
        MDC.put(Correlation.MDC_KEY, "c-1");
        assertThat(Correlation.current()).isEqualTo("c-1");
        AtomicReference<String> seen = new AtomicReference<>();
        Runnable decorated = new MdcTaskDecorator().decorate(() -> seen.set(MDC.get(Correlation.MDC_KEY)));
        MDC.clear();
        Thread t = new Thread(decorated);
        t.start();
        t.join();
        assertThat(seen.get()).isEqualTo("c-1");
        decorated.run();
        assertThat(MDC.get(Correlation.MDC_KEY)).isNull();
        MDC.put(Correlation.MDC_KEY, "caller");
        decorated.run();
        assertThat(MDC.get(Correlation.MDC_KEY)).isEqualTo("caller");
    }

    @Test
    void apiKeysAndErrors() {
        ApiKeyRegistry keys = new ApiKeyRegistry(Map.of("A", "secret-a", "B", ""));
        assertThat(keys.nameOf("secret-a")).contains("A");
        assertThat(keys.nameOf("secret-b")).isEmpty();
        assertThat(keys.nameOf("")).isEmpty();
        assertThat(keys.nameOf(null)).isEmpty();
        for (ErrorCode code : ErrorCode.values()) {
            assertThat(code.type()).startsWith(ErrorCode.TYPE_PREFIX);
            assertThat(code.title()).isNotBlank();
        }
        assertThat(ApiException.forbidden().code()).isEqualTo(ErrorCode.FORBIDDEN);
        assertThat(ApiException.notFound("x").code()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(ApiException.conflict("x").code()).isEqualTo(ErrorCode.CONFLICT);
        assertThat(ApiException.serverError("x", null).code()).isEqualTo(ErrorCode.INTERNAL_SERVER_ERROR);
        assertThatThrownBy(() -> {
                    throw new NeighbourException("signer", 503, "x", null);
                })
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    void theBreakerCountsEveryServerError() {
        assertThat(NeighbourFactory.failed(new NeighbourResponse(503, new byte[0])))
                .isTrue();
        assertThat(NeighbourFactory.failed(new NeighbourResponse(502, new byte[0])))
                .isTrue();
        assertThat(NeighbourFactory.failed(new NeighbourResponse(504, new byte[0])))
                .isTrue();
        assertThat(NeighbourFactory.failed(new NeighbourResponse(500, new byte[0])))
                .isTrue();
        assertThat(NeighbourFactory.failed(new NeighbourResponse(507, new byte[0])))
                .isTrue();
        assertThat(NeighbourFactory.failed(new NeighbourResponse(404, new byte[0])))
                .isFalse();
        assertThat(NeighbourFactory.failed(new NeighbourResponse(200, new byte[0])))
                .isFalse();
        assertThat(NeighbourFactory.failed("other")).isFalse();
    }

    @Test
    void anExpiredTokenIsRefusedWithoutClockSkew() {
        OAuth2TokenValidator<Jwt> validator =
                SecuritySupport.tokenValidator("http://kc/realms/simpl", List.of("contract-manager", " "));
        Instant now = Instant.now();
        assertThat(validator.validate(token(now.plusSeconds(60), "http://kc/realms/simpl", "contract-manager"))
                        .hasErrors())
                .isFalse();
        assertThat(validator.validate(token(now.minusSeconds(2), "http://kc/realms/simpl", "contract-manager"))
                        .hasErrors())
                .isTrue();
        assertThat(validator.validate(token(now.plusSeconds(60), "http://other", "contract-manager"))
                        .hasErrors())
                .isTrue();
        assertThat(validator.validate(token(now.plusSeconds(60), "http://kc/realms/simpl", "account"))
                        .hasErrors())
                .isTrue();
        assertThat(SecuritySupport.tokenValidator(null, null)
                        .validate(token(now.plusSeconds(60), "x", "y"))
                        .hasErrors())
                .isFalse();
    }

    private static Jwt token(Instant expires, String issuer, String audience) {
        return Jwt.withTokenValue("t")
                .header("alg", "RS256")
                .issuer(issuer)
                .audience(List.of(audience))
                .issuedAt(expires.minusSeconds(120))
                .expiresAt(expires)
                .subject("u")
                .build();
    }
}

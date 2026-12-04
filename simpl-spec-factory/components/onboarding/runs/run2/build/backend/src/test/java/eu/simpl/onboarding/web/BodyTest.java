package eu.simpl.onboarding.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.simpl.onboarding.domain.Enums.Strategy;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** D31 strict body reading: no coercion, unknown properties refused, read-only ignored. */
class BodyTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static Body body(String json) {
        return Body.object(JSON.readTree(json));
    }

    private static void invalid(Runnable r, String detail) {
        assertThatThrownBy(r::run).isInstanceOf(ApiException.class)
                .satisfies(e -> {
                    ApiException a = (ApiException) e;
                    assertThat(a.type()).isEqualTo(ProblemType.INVALID_INPUT);
                    assertThat(a.detail()).contains(detail);
                });
    }

    @Test
    void onlyObjectsAndArrays() {
        invalid(() -> Body.object(JSON.readTree("[]")), "must be a JSON object");
        invalid(() -> Body.object(null), "must be a JSON object");
        invalid(() -> Body.array(JSON.readTree("{}"), 5), "must be a JSON array");
        invalid(() -> Body.array(JSON.readTree("[1,2,3]"), 2), "more than 2 items");
        assertThat(Body.array(JSON.readTree("[1,2]"), 2)).hasSize(2);
    }

    @Test
    void unknownPropertiesAreRefusedReadOnlyIgnored() {
        Body b = body("{\"name\":\"x\",\"id\":\"ignored\"}");
        assertThat(b.allow(Set.of("name"), Set.of("id"))).isSameAs(b);
        invalid(() -> body("{\"name\":\"x\",\"evil\":1}").allow(Set.of("name"), Set.of()), "'evil' is not accepted");
    }

    @Test
    void stringsAreNotCoerced() {
        invalid(() -> body("{\"name\":5}").str("name", true, 1, 10), "must be a string");
        invalid(() -> body("{}").str("name", true, 1, 10), "is required");
        invalid(() -> body("{\"name\":\"\"}").str("name", true, 1, 10), "1 to 10 characters");
        assertThat(body("{\"name\":null}").str("name", false, 1, 10)).isNull();
        assertThat(body("{\"name\":\" a \"}").trimmed("name", 10)).isEqualTo("a");
        invalid(() -> body("{\"name\":\"   \"}").trimmed("name", 10), "must not be blank");
    }

    @Test
    void plainText() {
        assertThat(body("{\"c\":\"line\\nnext\\ttab\"}").plainText("c", true, 1, 100)).contains("\n");
        invalid(() -> body("{\"c\":\"bell\\u0007\"}").plainText("c", true, 1, 100), "plain text");
        invalid(() -> body("{\"c\":\"nul\\u0000\"}").str("c", true, 1, 100), "NUL characters");
        assertThat(Body.isPlainText(null)).isTrue();
    }

    @Test
    void booleansIntegersAndEnums() {
        assertThat(body("{\"b\":true}").bool("b", true)).isTrue();
        invalid(() -> body("{\"b\":\"true\"}").bool("b", true), "must be a boolean");
        invalid(() -> body("{}").bool("b", true), "is required");
        assertThat(body("{\"n\":5}").integer("n", true, 1, 10)).isEqualTo(5L);
        invalid(() -> body("{\"n\":5.5}").integer("n", true, 1, 10), "must be an integer");
        invalid(() -> body("{\"n\":\"5\"}").integer("n", true, 1, 10), "must be an integer");
        invalid(() -> body("{\"n\":0}").integer("n", true, 1, 10), "between 1 and 10");
        assertThat(body("{}").integer("n", false, 1, 10)).isNull();
        assertThat(body("{\"s\":\"ALL\"}").enumValue("s", Strategy.class, true)).isEqualTo(Strategy.ALL);
        invalid(() -> body("{\"s\":\"all\"}").enumValue("s", Strategy.class, true), "unknown value");
    }

    @Test
    void uuidsAndDates() {
        assertThat(body("{\"id\":\"8c6b2d1a-5f3e-4a77-8d2c-000000000001\"}").uuid("id", true)).isNotNull();
        invalid(() -> body("{\"id\":\"8c6b2d1a\"}").uuid("id", true), "must be a UUID");
        invalid(() -> Body.parseUuid("1-1-1-1-1", "x"), "must be a UUID");
        assertThat(body("{\"t\":\"2026-01-01T01:00:00+01:00\"}").dateTime("t", true))
                .isEqualTo(Instant.parse("2026-01-01T00:00:00Z"));
        invalid(() -> body("{\"t\":\"2026-01-01\"}").dateTime("t", true), "RFC 3339");
    }

    @Test
    void childrenAndLists() {
        Body b = body("{\"o\":{\"id\":\"x\"},\"l\":[{},{}]}");
        assertThat(b.child("o", true).name("id")).isEqualTo("o.id");
        assertThat(b.child("missing", false)).isNull();
        invalid(() -> body("{\"o\":1}").child("o", true), "'o' must be an object");
        assertThat(b.list("l", true, 1, 2)).hasSize(2);
        invalid(() -> b.list("l", true, 3, 5), "3 to 5 items");
        invalid(() -> body("{\"l\":{}}").list("l", true, 0, 5), "must be an array");
        assertThat(b.has("o")).isTrue();
        assertThat(body("{\"o\":null}").has("o")).isFalse();
        assertThat(body("{\"o\":null}").present("o")).isTrue();
        JsonNode raw = b.raw("l");
        assertThat(raw.isArray()).isTrue();
    }
}

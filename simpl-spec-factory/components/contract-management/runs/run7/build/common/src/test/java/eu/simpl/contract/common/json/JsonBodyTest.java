package eu.simpl.contract.common.json;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.simpl.contract.common.web.ApiException;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class JsonBodyTest {
    enum Color {
        RED
    }

    static final JsonMapper M = new JsonMapper();

    @Test
    void parsesObjectsAndRefusesEverythingElse() {
        assertThat(JsonBody.parse(M, "{\"a\":1}", true).has("a")).isTrue();
        assertThat(JsonBody.parse(M, "", false).node().isEmpty()).isTrue();
        assertThatThrownBy(() -> JsonBody.parse(M, " ", true)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> JsonBody.parse(M, "{bad", true)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> JsonBody.parse(M, "[1]", true)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> JsonBody.tree(M, "null")).isInstanceOf(ApiException.class);
    }

    @Test
    void collectsEveryInvalidField() {
        JsonBody b = JsonBody.parse(
                        M,
                        "{\"id\":\"a b\",\"n\":1,\"x\":true,\"t\":\"\\u0001\",\"blank\":\"  \",\"u\":\"nope\",\"e\":\"BLUE\",\"d\":\"yesterday\",\"long\":\"abcdef\"}",
                        true)
                .allowOnly("id", "n", "t", "blank", "u", "e", "d", "long", "missingOk");
        assertThat(b.id("id", true)).isNull();
        assertThat(b.string("n", true, null, 1, 5)).isNull();
        assertThat(b.text("t", true, 1, 10)).isNull();
        assertThat(b.text("blank", true, 1, 10)).isNull();
        assertThat(b.uuid("u", true)).isNull();
        assertThat(b.enumValue("e", true, Color.class)).isNull();
        assertThat(b.dateTime("d", true)).isNull();
        assertThat(b.string("long", true, null, 1, 3)).isNull();
        assertThat(b.string("absent", true, null, 1, 3)).isNull();
        assertThat(b.string("missingOk", false, null, 1, 3)).isNull();
        assertThat(b.errors())
                .extracting("field")
                .containsExactlyInAnyOrder("x", "id", "n", "t", "blank", "u", "e", "d", "long", "absent");
        assertThatThrownBy(b::validate).isInstanceOf(ApiException.class);
    }

    @Test
    void readsValidValues() {
        JsonBody b = JsonBody.parse(
                M,
                "{\"id\":\"did:web:a-1\",\"p\":\"did:web:x.y\",\"u\":\"3FA85F64-5717-4562-B3FC-2C963F66AFA6\",\"e\":\"RED\",\"d\":\"2026-12-18T11:20:30+01:00\",\"t\":\"line\\nbreak\"}",
                true);
        assertThat(b.id("id", true)).isEqualTo("did:web:a-1");
        assertThat(b.participant("p", true)).isEqualTo("did:web:x.y");
        assertThat(b.uuid("u", true)).isEqualTo("3fa85f64-5717-4562-b3fc-2c963f66afa6");
        assertThat(b.enumValue("e", true, Color.class)).isEqualTo(Color.RED);
        assertThat(b.dateTime("d", true)).isEqualTo(Instant.parse("2026-12-18T10:20:30Z"));
        assertThat(b.text("t", true, 1, 20)).isEqualTo("line\nbreak");
        b.validate();
        assertThat(b.errors()).isEmpty();
    }

    @Test
    void pathValues() {
        assertThat(JsonBody.pathId("x", "abc:1-2")).isEqualTo("abc:1-2");
        assertThatThrownBy(() -> JsonBody.pathId("x", "a.b")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> JsonBody.pathId("x", null)).isInstanceOf(ApiException.class);
        assertThat(JsonBody.pathUuid("x", "3FA85F64-5717-4562-B3FC-2C963F66AFA6"))
                .startsWith("3fa8");
        assertThatThrownBy(() -> JsonBody.pathUuid("x", "1")).isInstanceOf(ApiException.class);
        assertThat(TextRules.isPlainText("a\tb\r\n")).isTrue();
        assertThat(TextRules.isPlainText("a\u0000")).isFalse();
    }
}

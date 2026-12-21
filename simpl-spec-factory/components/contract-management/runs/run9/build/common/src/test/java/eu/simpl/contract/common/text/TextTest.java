package eu.simpl.contract.common.text;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.common.web.FieldProblem;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.MissingNode;

class TextTest {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    enum Colour {
        RED,
        BLUE
    }

    private static JsonNode json(String text) {
        return MAPPER.readTree(text);
    }

    @Test
    void jsonFieldsReadsValidFields() {
        JsonFields fields = JsonFields.of(json("{\"id\":\"abc-1\",\"name\":\"Ann\",\"colour\":\"RED\",\"n\":null}"));
        fields.allowOnly(Set.of("id", "name", "colour", "n"));
        assertThat(fields.required("id", Patterns.ID)).isEqualTo("abc-1");
        assertThat(fields.optional("missing", Patterns.ID)).isNull();
        assertThat(fields.optional("id", null)).isEqualTo("abc-1");
        assertThat(fields.text("name", true, 10)).isEqualTo("Ann");
        assertThat(fields.text("n", false, 10)).isNull();
        assertThat(fields.enumValue("colour", Colour.class, true)).isEqualTo(Colour.RED);
        assertThat(fields.enumValue("absent", Colour.class, false)).isNull();
        assertThat(fields.has("id")).isTrue();
        assertThat(fields.has("n")).isFalse();
        assertThat(fields.has("absent")).isFalse();
        fields.done();
        assertThat(fields.problems()).isEmpty();
    }

    @Test
    void jsonFieldsCollectsEveryProblem() {
        JsonFields fields = JsonFields.of(json(
                "{\"id\":\"bad id\",\"extra\":1,\"num\":5,\"long\":\"abcdef\",\"empty\":\"\",\"ctl\":\"a\\u0001b\","
                        + "\"colour\":\"GREEN\",\"opt\":\"bad id\"}"));
        fields.allowOnly(Set.of("id", "num", "long", "empty", "ctl", "colour", "opt"));
        assertThat(fields.required("id", Patterns.ID)).isNull();
        assertThat(fields.required("missing", Patterns.ID)).isNull();
        assertThat(fields.optional("opt", Patterns.ID)).isNull();
        assertThat(fields.text("num", true)).isNull();
        assertThat(fields.text("long", true, 3)).isNull();
        assertThat(fields.text("empty", true, 3)).isNull();
        assertThat(fields.text("ctl", true, 10)).isNull();
        assertThat(fields.enumValue("colour", Colour.class, true)).isNull();
        fields.addProblem("custom", "is wrong");
        assertThat(fields.problems())
                .extracting(FieldProblem::field)
                .containsExactlyInAnyOrder(
                        "extra", "id", "missing", "opt", "num", "long", "empty", "ctl", "colour", "custom");
        assertThatThrownBy(fields::done)
                .isInstanceOfSatisfying(
                        ApiException.class, e -> assertThat(e.type().status()).isEqualTo(400));
    }

    @Test
    void jsonFieldsRefusesNul() {
        JsonFields fields = JsonFields.of(json("{\"a\":\"x\\u0000y\"}"));
        assertThat(fields.text("a", true)).isNull();
        assertThat(fields.problems()).extracting(FieldProblem::field).containsExactly("a");
    }

    @Test
    void jsonFieldsRefusesNonObjects() {
        assertThatThrownBy(() -> JsonFields.of(json("[1]"))).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> JsonFields.of(null)).isInstanceOf(ApiException.class);
        assertThat(JsonFields.ofOptional(null).problems()).isEmpty();
        assertThat(JsonFields.ofOptional(MissingNode.getInstance()).has("x")).isFalse();
        assertThat(JsonFields.ofOptional(json("null")).has("x")).isFalse();
        assertThat(JsonFields.ofOptional(json("{\"x\":\"y\"}")).has("x")).isTrue();
        assertThatThrownBy(() -> JsonFields.ofOptional(json("3"))).isInstanceOf(ApiException.class);
    }

    @Test
    void plainTextAllowsOnlyLineBreaks() {
        assertThat(PlainText.hasForbiddenControl("a\nb\r\nc")).isFalse();
        assertThat(PlainText.hasForbiddenControl("a\tb")).isTrue();
        assertThat(PlainText.hasForbiddenControl("a\u007fb")).isTrue();
        assertThat(PlainText.hasForbiddenControl("")).isFalse();
    }

    @Test
    void htmlAllowList() {
        assertThat(HtmlAllowList.isAllowed(
                        "<p>Hi <strong>you</strong></p><table><tr><td colspan=\"2\">x</td></tr></table>"))
                .isTrue();
        assertThat(HtmlAllowList.isAllowed("<script>alert(1)</script>")).isFalse();
        assertThat(HtmlAllowList.isAllowed("<p onclick=\"x()\">a</p>")).isFalse();
        assertThat(HtmlAllowList.isAllowed("<a href=\"http://x\">a</a>")).isFalse();
    }

    @Test
    void sha256Hex() {
        assertThat(Sha256.hexOfUtf8("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assertThat(Patterns.SHA256_HEX.matcher(Sha256.hex(new byte[0])).matches())
                .isTrue();
    }

    @Test
    void patterns() {
        assertThat(Patterns.ID.matcher("urn:abc-1").matches()).isTrue();
        assertThat(Patterns.ID.matcher("a b").matches()).isFalse();
        assertThat(Patterns.ID.matcher("a".repeat(129)).matches()).isFalse();
        assertThat(Patterns.PARTICIPANT_ID.matcher("did:web:x.example%3A8080_a").matches())
                .isTrue();
        assertThat(Patterns.UUID.matcher("0193a6f0-0000-7000-8000-000000000000").matches())
                .isTrue();
    }
}

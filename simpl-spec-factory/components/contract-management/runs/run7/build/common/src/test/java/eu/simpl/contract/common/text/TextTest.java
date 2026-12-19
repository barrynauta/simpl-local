package eu.simpl.contract.common.text;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class TextTest {
    @Test
    void htmlAllowList() {
        assertThat(HtmlPolicy.isAllowed("<table><tr><td colspan=\"2\">A</td></tr></table><p>x</p><h3>t</h3>"))
                .isTrue();
        assertThat(HtmlPolicy.isAllowed("plain text with http://example.test")).isTrue();
        assertThat(HtmlPolicy.isAllowed("<script>alert(1)</script>")).isFalse();
        assertThat(HtmlPolicy.isAllowed("<p onclick=\"x()\">a</p>")).isFalse();
        assertThat(HtmlPolicy.isAllowed("<a href=\"http://x\">a</a>")).isFalse();
        assertThat(HtmlPolicy.isAllowed("<img src=x>")).isFalse();
        assertThat(HtmlPolicy.isAllowed("<td style=\"color:red\">a</td>")).isFalse();
    }

    @Test
    void sha256() {
        assertThat(Hashes.sha256("abc")).isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assertThat(Hashes.sha256(new byte[0])).hasSize(64);
    }

    @Test
    void times() {
        assertThat(Times.format(Instant.parse("2026-12-18T10:20:30.123456Z"))).isEqualTo("2026-12-18T10:20:30.123Z");
        assertThat(Times.format(null)).isNull();
        assertThat(Times.now()).isNotNull();
    }
}

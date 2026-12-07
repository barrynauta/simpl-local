package eu.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EmailRendererTest {

    private static final UUID PID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private static Map<String, String> texts() {
        Map<String, String> t = new HashMap<>();
        t.put("offb.email.subject", "Off-boarded from {dataSpaceName}: {organization}");
        t.put("offb.email.body.greeting", "Dear {organization},");
        t.put("offb.email.body.what", "On {offboardedAt} {governanceAuthorityName} off-boarded {participantId}.");
        t.put("offb.email.body.effects", "Effects.");
        t.put("offb.email.body.final", "Final {unknown}.");
        t.put("offb.email.body.contact", "Contact {governanceAuthorityContact}");
        t.put("offb.email.body.reference", "Ref {offboardingId}");
        return t;
    }

    private static EmailRenderer renderer() {
        return new EmailRenderer(texts(), "DS", "Authority", "help@x.example", ZoneId.of("Europe/Brussels"));
    }

    @Test
    void rendersSubjectAndBody() {
        EmailRenderer.Email email = renderer().render("Acme", PID, OID, Instant.parse("2026-03-04T23:30:00Z"));
        assertThat(email.subject()).isEqualTo("Off-boarded from DS: Acme");
        assertThat(email.body()).isEqualTo("Dear Acme,\n\nOn 5 March 2026 Authority off-boarded " + PID + ".\n\nEffects.\n\nFinal {unknown}.\n\n"
                + "Contact help@x.example\n\nRef " + OID);
    }

    @Test
    void cleanRemovesControlCharactersAndCuts() {
        assertThat(EmailRenderer.clean(null)).isEmpty();
        assertThat(EmailRenderer.clean("a\r\nb\tc\u0085d e f")).isEqualTo("abcdef");
        assertThat(EmailRenderer.clean("x".repeat(255))).hasSize(255);
        assertThat(EmailRenderer.clean("x".repeat(300))).hasSize(255);
        String emoji = "😀";
        assertThat(EmailRenderer.clean(emoji.repeat(256)).codePointCount(0, EmailRenderer.clean(emoji.repeat(256)).length())).isEqualTo(255);
    }

    @Test
    void organizationIsCleanedInRender() {
        EmailRenderer.Email email = renderer().render("Ac\r\nme", PID, OID, Instant.parse("2026-03-04T10:00:00Z"));
        assertThat(email.subject()).isEqualTo("Off-boarded from DS: Acme");
    }

    @Test
    void replacementIsLiteral() {
        EmailRenderer.Email email = renderer().render("A$1\\b", PID, OID, Instant.parse("2026-03-04T10:00:00Z"));
        assertThat(email.subject()).contains("A$1\\b");
    }

    @Test
    void fillAndMissingText() {
        assertThat(EmailRenderer.fill("a {x} b {y}", Map.of("x", "1"))).isEqualTo("a 1 b {y}");
        assertThatThrownBy(() -> EmailRenderer.fill(null, Map.of())).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void missingBodyKeyFails() {
        Map<String, String> t = texts();
        t.remove("offb.email.body.final");
        EmailRenderer r = new EmailRenderer(t, "DS", "A", "c", ZoneId.of("UTC"));
        assertThatThrownBy(() -> r.render("Acme", PID, OID, Instant.now())).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void bodyKeysOrder() {
        assertThat(EmailRenderer.BODY_KEYS).hasSize(6);
        assertThat(EmailRenderer.BODY_KEYS.get(0)).isEqualTo("offb.email.body.greeting");
    }
}

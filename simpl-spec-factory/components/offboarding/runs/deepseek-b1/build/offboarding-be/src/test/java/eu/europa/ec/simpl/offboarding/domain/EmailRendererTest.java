package eu.europa.ec.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class EmailRendererTest {

    private final EmailRenderer renderer = new EmailRenderer();

    @Test
    void subjectNamesTheOrganisationAndTheDataSpace() {
        String subject = renderer.subject("Acme", "Example Health Data Space");
        assertThat(subject).isEqualTo("Acme has been offboarded from the data space Example Health Data Space");
    }

    @Test
    void bodyContainsEveryPlaceholderValue() {
        String body = renderer.body(
                "Acme",
                "participant-1",
                "offb-1",
                Instant.parse("2026-12-11T10:00:00Z"),
                ZoneId.of("Europe/Brussels"),
                "Example Health Data Space",
                "Example Governance Authority",
                "support@ga.example");
        assertThat(body).contains("Acme");
        assertThat(body).contains("participant-1");
        assertThat(body).contains("offb-1");
        assertThat(body).contains("Example Governance Authority");
        assertThat(body).contains("support@ga.example");
        assertThat(body).contains("11 December 2026");
    }

    @Test
    void controlCharactersAreStrippedFromTheSubject() {
        assertThat(renderer.subject("Acme\nInc", "DS")).isEqualTo("AcmeInc has been offboarded from the data space DS");
    }

    @Test
    void overlyLongValuesAreCutTo255Characters() {
        String longOrg = "a".repeat(300);
        String subject = renderer.subject(longOrg, "DS");
        assertThat(subject).doesNotContain("a".repeat(256));
        assertThat(subject).contains("a".repeat(255));
    }

    @Test
    void nullValuesRenderAsEmpty() {
        assertThat(renderer.subject(null, "DS")).isEqualTo(" has been offboarded from the data space DS");
    }
}

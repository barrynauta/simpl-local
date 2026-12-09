package eu.europa.ec.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.europa.ec.simpl.offboarding.domain.CheckEvaluator.AgentCounts;
import eu.europa.ec.simpl.offboarding.domain.Model.Check;
import eu.europa.ec.simpl.offboarding.domain.Model.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.Model.Outcome;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class DomainTest {
    static final ZoneId BRU = ZoneId.of("Europe/Brussels");

    @Test
    void saturdayRequestCountsFromMondayAndExpiresThursdayMidnight() { // OFFB-25/AC22
        Instant sat = Instant.parse("2026-12-05T09:00:00Z");
        assertThat(WorkingDays.expiresAt(sat, BRU, 3, null)).isEqualTo(Instant.parse("2026-12-09T23:00:00Z"));
    }

    @Test
    void summerTimeEndKeepsLocalTime() { // OFFB-25/AC23
        Instant fri = Instant.parse("2026-10-23T12:00:00Z");
        assertThat(WorkingDays.expiresAt(fri, BRU, 3, null)).isEqualTo(Instant.parse("2026-10-28T13:00:00Z"));
    }

    @Test
    void fridayTenExpiresWednesdayTen() { // D112
        Instant fri = Instant.parse("2026-12-04T09:00:00Z");
        assertThat(WorkingDays.expiresAt(fri, BRU, 3, null)).isEqualTo(Instant.parse("2026-12-09T09:00:00Z"));
        Instant sun = Instant.parse("2026-12-06T09:00:00Z");
        assertThat(WorkingDays.expiresAt(sun, BRU, 3, null)).isEqualTo(Instant.parse("2026-12-09T23:00:00Z"));
    }

    @Test
    void fixedPeriodReplacesWorkingDays() { // E107
        Instant t = Instant.parse("2026-12-05T09:00:00Z");
        assertThat(WorkingDays.expiresAt(t, BRU, 3, Duration.ofSeconds(20))).isEqualTo(t.plusSeconds(20));
        assertThat(WorkingDays.expiresAt(t, BRU, 3, Duration.ZERO)).isEqualTo(Instant.parse("2026-12-09T23:00:00Z"));
    }

    @Test
    void base58MatchesBitcoinAlphabet() {
        assertThat(CredentialIdFunction.base58(new byte[] {0, 0, 1})).isEqualTo("112");
        assertThat(CredentialIdFunction.base58("hello world".getBytes())).isEqualTo("StV1DL6CwTryKyV");
    }

    @Test
    void credentialIdIsWithin64Characters() { // D119
        byte[] spki = new byte[91];
        Arrays.fill(spki, (byte) 7);
        String id = CredentialIdFunction.ofPublicKeyInfo(spki);
        assertThat(id).startsWith("zQm").hasSizeLessThanOrEqualTo(48);
        assertThat(CredentialIdFunction.ofPublicKeyInfo(spki)).isEqualTo(id);
    }

    @Test
    void contractCheckRules() { // OFFB-5, C3
        assertThat(CheckEvaluator.contracts(List.of(new AgentCounts(0, 0)), false)
                        .outcome())
                .isEqualTo(Outcome.PASSED);
        CheckOutcome failed = CheckEvaluator.contracts(List.of(new AgentCounts(2, 1), new AgentCounts(0, 0)), false);
        assertThat(failed.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(failed.activeCount()).isEqualTo(3);
        assertThat(CheckEvaluator.contracts(Arrays.asList(new AgentCounts(1, 0), null), false))
                .isEqualTo(CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE));
        assertThat(CheckEvaluator.contracts(List.of(new AgentCounts(0, 2)), true)
                        .activeCount())
                .isNull();
        assertThat(CheckEvaluator.contracts(List.of(new AgentCounts(0, 2)), true)
                        .outcome())
                .isEqualTo(Outcome.NOT_POSSIBLE);
    }

    @Test
    void resourceDescriptionRules() { // OFFB-6
        assertThat(CheckEvaluator.resourceDescriptions(0).outcome()).isEqualTo(Outcome.PASSED);
        assertThat(CheckEvaluator.resourceDescriptions(3).activeCount()).isEqualTo(3);
        assertThat(CheckEvaluator.resourceDescriptions(null).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
    }

    @Test
    void stopAndForceRules() { // OB-R08, F2
        List<CheckOutcome> np = List.of(
                CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE),
                CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_APPLICABLE));
        List<CheckOutcome> failed = List.of(
                CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE),
                CheckOutcome.failed(Check.ACTIVE_RESOURCE_DESCRIPTIONS, 1));
        List<CheckOutcome> passed = List.of(CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.PASSED));
        assertThat(CheckEvaluator.stops(np)).isTrue();
        assertThat(CheckEvaluator.stopsForced(np)).isFalse();
        assertThat(CheckEvaluator.stopsForced(failed)).isTrue();
        assertThat(CheckEvaluator.stops(passed)).isFalse();
        assertThat(CheckEvaluator.forceable(np)).isTrue();
        assertThat(CheckEvaluator.forceable(failed)).isFalse();
        assertThat(CheckEvaluator.forceable(passed)).isFalse();
    }

    @Test
    void emailIsRenderedInTheAuthorityTimeZone() { // OFFB-12/AC10
        EmailRenderer.Rendered r = EmailRenderer.render(
                "ACME Corp",
                "26fa5d4f-ff89-490d-ba3e-fac0a33cb26f",
                "0193a6f2-6c1e-7a51-9b0e-3f2d4c8a1b77",
                Instant.parse("2026-12-04T23:30:00Z"),
                BRU,
                "Example Health Data Space",
                "Example Governance Authority",
                "support@ga.example");
        assertThat(r.subject())
                .isEqualTo("ACME Corp has been offboarded from the data space Example Health Data Space");
        assertThat(r.message())
                .contains("On 5 December 2026, the governance authority Example Governance Authority")
                .contains("support@ga.example")
                .doesNotContain("{")
                .endsWith("Reference: 0193a6f2-6c1e-7a51-9b0e-3f2d4c8a1b77. This message was sent automatically;"
                        + " please do not reply to it.");
        assertThat(r.message().split("\n\n")).hasSize(6);
    }

    @Test
    void placeholdersLoseLineBreaksAndAreCut() { // OFFB-12/AC12, D151
        EmailRenderer.Rendered r = EmailRenderer.render(
                "ACME Corp\r\nBcc: x@evil.example", "p", "o", Instant.EPOCH, ZoneOffset.UTC, "D", "A", "c");
        assertThat(r.subject()).doesNotContain("\r").doesNotContain("\n").contains("Bcc: x@evil.example");
        assertThat(EmailRenderer.clean("x".repeat(300))).hasSize(255);
        assertThat(EmailRenderer.clean(null)).isEmpty();
    }

    @Test
    void clockTruncatesToMicrosAndCanBeSet() { // D159, E117
        Clock fixed = Clock.fixed(Instant.parse("2026-12-09T10:00:00.123456789Z"), ZoneOffset.UTC);
        DomainClock c = new DomainClock(fixed, true);
        assertThat(c.now()).isEqualTo(Instant.parse("2026-12-09T10:00:00.123456Z"));
        c.set(Instant.parse("2026-12-05T09:00:00Z"));
        assertThat(c.now()).isEqualTo(Instant.parse("2026-12-05T09:00:00Z"));
        c.reset();
        assertThat(c.now()).isEqualTo(Instant.parse("2026-12-09T10:00:00.123456Z"));
        DomainClock off = new DomainClock(fixed, false);
        assertThatThrownBy(() -> off.set(Instant.EPOCH)).isInstanceOf(IllegalStateException.class);
    }
}

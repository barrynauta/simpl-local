package eu.europa.ec.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.InetAddress;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DomainRulesTest {

    static final ZoneId BRUSSELS = ZoneId.of("Europe/Brussels");

    @Test
    void credentialIdIsBase58OfTheSha256Multihash() {
        // Multihash of SHA-256 over the empty input, base58btc, multibase prefix z (D119).
        assertThat(CredentialIdFunction.ofSubjectPublicKeyInfo(new byte[0]))
                .isEqualTo("zQmdfTbBqBPQ7VNxZEYEj14VmRuZBkqFbiwReogJgS1zR1n");
    }

    @Test
    void addressGuardChecksNamesAndRanges() throws Exception {
        AddressGuard guard = new AddressGuard(List.of(".example"), List.of("10.0.0.0/8", "fc00::/7", "192.0.2.7"));
        assertThat(guard.hostAllowed("agent-01.example")).isTrue();
        assertThat(guard.hostAllowed("AGENT-01.EXAMPLE")).isTrue();
        assertThat(guard.hostAllowed("agent.other")).isFalse();
        assertThat(guard.hostAllowed("localhost")).isFalse();
        assertThat(guard.hostAllowed("10.0.0.1")).isFalse();
        assertThat(guard.hostAllowed("a:b.example")).isFalse();
        assertThat(guard.hostAllowed("-bad.example")).isFalse();
        assertThat(guard.hostAllowed(null)).isFalse();
        assertThat(guard.hostAllowed(" ")).isFalse();
        assertThat(guard.hostAllowed("x".repeat(250) + ".example")).isFalse();
        assertThat(guard.addressAllowed(InetAddress.getByName("10.1.2.3"))).isFalse();
        assertThat(guard.addressAllowed(InetAddress.getByName("11.1.2.3"))).isTrue();
        assertThat(guard.addressAllowed(InetAddress.getByName("192.0.2.7"))).isFalse();
        assertThat(guard.addressAllowed(InetAddress.getByName("192.0.2.8"))).isTrue();
        assertThat(guard.addressAllowed(InetAddress.getByName("fd00::1"))).isFalse();
        assertThat(guard.addressAllowed(InetAddress.getByName("2001:db8::1"))).isTrue();
        assertThatThrownBy(() -> new AddressGuard(List.of(), List.of())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void breakerOpensAfterConsecutiveFailuresAndClosesAfterThePeriod() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-01T10:00:00Z"));
        CircuitBreaker breaker = new CircuitBreaker(3, Duration.ofSeconds(60), clock);
        breaker.recordFailure("a");
        breaker.recordFailure("a");
        assertThat(breaker.isOpen("a")).isFalse();
        breaker.recordSuccess("a");
        breaker.recordFailure("a");
        breaker.recordFailure("a");
        assertThat(breaker.isOpen("a")).isFalse();
        breaker.recordFailure("a");
        assertThat(breaker.isOpen("a")).isTrue();
        assertThat(breaker.isOpen("b")).isFalse();
        clock.now = clock.now.plusSeconds(61);
        assertThat(breaker.isOpen("a")).isFalse();
        breaker.recordFailure("a");
        assertThat(breaker.isOpen("a")).isFalse();
    }

    @Test
    void forcedRequestsExpireAfterThreeWorkingDays() {
        ForcedRequestExpiry expiry = new ForcedRequestExpiry(3, BRUSSELS, null);
        // Monday 10:00 local gives Thursday 10:00 local.
        assertThat(expiry.expiresAt(Instant.parse("2026-12-07T09:00:00Z")))
                .isEqualTo(Instant.parse("2026-12-10T09:00:00Z"));
        // Thursday gives Tuesday.
        assertThat(expiry.expiresAt(Instant.parse("2026-12-10T09:00:00Z")))
                .isEqualTo(Instant.parse("2026-12-15T09:00:00Z"));
        // Saturday counts from Monday 00:00: Thursday 00:00 local.
        assertThat(expiry.expiresAt(Instant.parse("2026-12-12T15:00:00Z")))
                .isEqualTo(Instant.parse("2026-12-16T23:00:00Z"));
        // Summer time starts on 29 March 2026: the local time of day is kept.
        assertThat(expiry.expiresAt(Instant.parse("2026-03-26T09:00:00Z")))
                .isEqualTo(Instant.parse("2026-03-31T08:00:00Z"));
        ForcedRequestExpiry fixed = new ForcedRequestExpiry(3, BRUSSELS, Duration.ofSeconds(20));
        assertThat(fixed.expiresAt(Instant.parse("2026-12-07T09:00:00Z")))
                .isEqualTo(Instant.parse("2026-12-07T09:00:20Z"));
        assertThatThrownBy(() -> new ForcedRequestExpiry(0, BRUSSELS, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void reasonRuleCountsCodePointsAndRefusesBlankText() {
        assertThat(ReasonRule.violation(null)).isNotNull();
        assertThat(ReasonRule.violation("short")).isNotNull();
        assertThat(ReasonRule.violation(" ".repeat(25))).isNotNull();
        assertThat(ReasonRule.violation("x".repeat(2001))).isNotNull();
        assertThat(ReasonRule.violation("x".repeat(2000))).isNull();
        assertThat(ReasonRule.violation("x".repeat(20))).isNull();
        assertThat(ReasonRule.violation("x".repeat(19))).isNotNull();
        assertThat(ReasonRule.violation("😀".repeat(20))).isNull();
    }

    @Test
    void placeholdersAreCleanedAndCut() {
        assertThat(TextSanitizer.placeholder("ACME\u0000\nCorp")).isEqualTo("ACMECorp");
        assertThat(TextSanitizer.placeholder("x".repeat(300))).hasSize(255);
        assertThat(TextSanitizer.placeholder(null)).isNotNull();
    }

    @Test
    void emailIsRenderedFromTheTexts() {
        EmailRenderer renderer = new EmailRenderer(
                "Example Health Data Space", "Example Governance Authority", "support@ga.example", BRUSSELS);
        UUID participant = UUID.fromString("26fa5d4f-ff89-490d-ba3e-fac0a33cb26f");
        UUID attempt = UUID.fromString("0193a6f2-6c1e-7a51-9b0e-3f2d4c8a1b77");
        EmailRenderer.Rendered mail =
                renderer.render("ACME Corp", participant, attempt, Instant.parse("2026-12-04T10:00:00Z"));
        assertThat(mail.subject())
                .isEqualTo("ACME Corp has been offboarded from the data space Example Health Data Space");
        assertThat(mail.message())
                .startsWith("Dear representative of ACME Corp,\n\nOn 4 December 2026, the governance authority "
                        + "Example Governance Authority offboarded ACME Corp (participant id " + participant + ")")
                .contains("support@ga.example")
                .endsWith(
                        "Reference: " + attempt + ". This message was sent automatically; please do not reply to it.");
    }

    @Test
    void checksDecideWhetherTheAttemptGoesOn() {
        CheckOutcome passed = CheckOutcome.counted(CheckType.ACTIVE_CONTRACTS, 0);
        CheckOutcome failed = CheckOutcome.counted(CheckType.ACTIVE_CONTRACTS, 3);
        CheckOutcome notPossible = CheckOutcome.of(CheckType.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_POSSIBLE);
        assertThat(passed.outcome()).isEqualTo(Outcome.PASSED);
        assertThat(failed.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(failed.activeCount()).isEqualTo(3);
        assertThat(passed.activeCount()).isNull();
        assertThat(CheckEvaluator.allPassed(List.of(passed, CheckEvaluator.resourcesNotApplicable())))
                .isTrue();
        assertThat(CheckEvaluator.allPassed(List.of(passed, notPossible))).isFalse();
        assertThat(CheckEvaluator.forceable(OffboardingResult.STOPPED, List.of(passed, notPossible)))
                .isTrue();
        assertThat(CheckEvaluator.forceable(OffboardingResult.STOPPED, List.of(failed, notPossible)))
                .isFalse();
        assertThat(CheckEvaluator.forceable(OffboardingResult.COMPLETED, List.of(passed, notPossible)))
                .isFalse();
        assertThat(CheckEvaluator.forceable(OffboardingResult.STOPPED, List.of(passed, passed)))
                .isFalse();
        assertThat(CheckEvaluator.contracts(List.of(), false).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
        assertThat(CheckEvaluator.contracts(List.of(AgentAnswer.count(0, 0)), true)
                        .outcome())
                .isEqualTo(Outcome.NOT_POSSIBLE);
        assertThat(CheckEvaluator.contracts(List.of(AgentAnswer.count(0, 0), AgentAnswer.notPossible()), false)
                        .outcome())
                .isEqualTo(Outcome.NOT_POSSIBLE);
        assertThat(CheckEvaluator.contracts(List.of(AgentAnswer.count(1, 0), AgentAnswer.notPossible()), false)
                        .outcome())
                .isEqualTo(Outcome.NOT_POSSIBLE);
        assertThat(CheckEvaluator.contracts(List.of(AgentAnswer.count(0, 0)), false)
                        .outcome())
                .isEqualTo(Outcome.PASSED);
        assertThat(CheckEvaluator.contractsWithoutAgents(true, false).outcome()).isEqualTo(Outcome.NOT_APPLICABLE);
        assertThat(CheckEvaluator.contractsWithoutAgents(true, true).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
        assertThat(CheckEvaluator.contractsWithoutAgents(false, false).outcome())
                .isEqualTo(Outcome.NOT_POSSIBLE);
        assertThat(CheckEvaluator.resources(null).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
        assertThat(CheckEvaluator.resources(2).activeCount()).isEqualTo(2);
        assertThat(Outcome.NOT_APPLICABLE.letsOffboardingGoOn()).isTrue();
        assertThat(Outcome.NOT_POSSIBLE.letsOffboardingGoOn()).isFalse();
    }

    @Test
    void statusOrderAndRequestExpiry() {
        assertThat(ParticipantStatus.OFFBOARDED.isAfter(ParticipantStatus.OFFBOARDING))
                .isTrue();
        assertThat(ParticipantStatus.ACTIVE.isAfter(ParticipantStatus.OFFBOARDING))
                .isFalse();
        Instant at = Instant.parse("2026-12-01T10:00:00Z");
        ForcedRequest pending = new ForcedRequest(
                UUID.randomUUID(),
                UUID.randomUUID(),
                RequestState.PENDING,
                "reason",
                UUID.randomUUID(),
                "operator1",
                at,
                at.plusSeconds(60),
                null,
                null,
                null);
        assertThat(pending.effectiveState(at)).isEqualTo(RequestState.PENDING);
        assertThat(pending.effectiveState(at.plusSeconds(60))).isEqualTo(RequestState.EXPIRED);
        assertThat(pending.withEffectiveState(at.plusSeconds(61)).state()).isEqualTo(RequestState.EXPIRED);
        assertThat(pending.withEffectiveState(at)).isSameAs(pending);
    }

    @Test
    void deadlinesCapTimeouts() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-01T10:00:00Z"));
        Deadline d = Deadline.in(clock, Duration.ofSeconds(10));
        assertThat(d.cap(Duration.ofSeconds(30))).isEqualTo(Duration.ofSeconds(10));
        assertThat(d.cap(Duration.ofSeconds(3))).isEqualTo(Duration.ofSeconds(3));
        Deadline shorter = Deadline.in(clock, Duration.ofSeconds(5));
        assertThat(d.earliest(shorter)).isSameAs(shorter);
        assertThat(shorter.earliest(d)).isSameAs(shorter);
        clock.now = clock.now.plusSeconds(11);
        assertThat(d.expired()).isTrue();
        assertThat(d.remaining()).isEqualTo(Duration.ZERO);
        assertThat(HexFormat.of().formatHex(new byte[] {1})).isEqualTo("01");
    }

    static final class MutableClock extends Clock {
        Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}

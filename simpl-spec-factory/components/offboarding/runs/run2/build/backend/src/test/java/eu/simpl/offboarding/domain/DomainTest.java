package eu.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.simpl.offboarding.domain.CheckEvaluator.AgentAnswer;
import eu.simpl.offboarding.domain.Types.Agent;
import eu.simpl.offboarding.domain.Types.CheckOutcome;
import eu.simpl.offboarding.domain.Types.CheckType;
import eu.simpl.offboarding.domain.Types.CredentialStatus;
import eu.simpl.offboarding.domain.Types.Outcome;
import eu.simpl.offboarding.domain.Types.ParticipantRole;
import java.nio.charset.StandardCharsets;
import java.security.KeyPairGenerator;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DomainTest {

    private static final ZoneId BRUSSELS = ZoneId.of("Europe/Brussels");

    // ------------------------------------------------------------ expiry (A36, D112, OFFB-25 AC22 and AC23)

    @Test
    void saturdayRequestCountsFromMonday() {
        // Sat 5 Dec 2026 10:00 Brussels: three working days from Mon 00:00 end Wed 9 Dec 00:00 local = 23:00Z on 8 Dec?
        Instant requested = Instant.parse("2026-12-05T09:00:00Z");
        Instant expires = ExpiryCalculator.expiresAt(requested, BRUSSELS, 3, null);
        assertThat(expires).isEqualTo(Instant.parse("2026-12-09T23:00:00Z"));
    }

    @Test
    void fridayRequestKeepsLocalTimeAcrossSummerTimeEnd() {
        // Fri 23 Oct 2026 14:00 local (CEST); summer time ends 25 Oct; Wed 28 Oct 14:00 CET = 13:00Z
        Instant expires = ExpiryCalculator.expiresAt(Instant.parse("2026-10-23T12:00:00Z"), BRUSSELS, 3, null);
        assertThat(expires).isEqualTo(Instant.parse("2026-10-28T13:00:00Z"));
    }

    @Test
    void fridayMorningExpiresWednesdayMorning() {
        Instant expires = ExpiryCalculator.expiresAt(Instant.parse("2026-12-04T09:00:00Z"), BRUSSELS, 3, null);
        assertThat(expires).isEqualTo(Instant.parse("2026-12-09T09:00:00Z"));
    }

    @Test
    void fixedPeriodOverridesWorkingDays() {
        Instant now = Instant.parse("2026-12-04T09:00:00Z");
        assertThat(ExpiryCalculator.expiresAt(now, BRUSSELS, 3, Duration.ofSeconds(20)))
                .isEqualTo(now.plusSeconds(20));
    }

    // ------------------------------------------------------------ credentialId (D119)

    @Test
    void credentialIdIsBase58Sha256Multihash() throws Exception {
        var kpg = KeyPairGenerator.getInstance("EC");
        kpg.initialize(256);
        byte[] spki = kpg.generateKeyPair().getPublic().getEncoded();
        String id = CredentialIds.fromSubjectPublicKeyInfo(spki);
        assertThat(id).startsWith("zQm").hasSize(47);
        assertThat(CredentialIds.withinPublishedLimit(id)).isTrue();
        assertThat(CredentialIds.withinPublishedLimit("x".repeat(65))).isFalse();
        assertThat(CredentialIds.base58(new byte[] {0, 0, 1})).isEqualTo("112");
        assertThat(CredentialIds.base58("hello".getBytes(StandardCharsets.US_ASCII))).isEqualTo("Cn8eVZg");
    }

    // ------------------------------------------------------------ e-mail (OFFB-3 AC10, AC12)

    @Test
    void emailHasEnglishDateAndCleanedValues() {
        var settings = new EmailRenderer.Settings("Space", "Authority", "ga@ga.example", BRUSSELS);
        UUID pid = UUID.randomUUID();
        UUID oid = UUID.randomUUID();
        var mail = EmailRenderer.render(settings, "Evil\r\nBcc: x@y.example Corp", pid, oid,
                Instant.parse("2026-12-05T22:30:00Z"));
        assertThat(mail.body()).contains("5 December 2026").contains(oid.toString()).contains(pid.toString());
        assertThat(mail.subject()).doesNotContain("\r").doesNotContain("\n").contains("EvilBcc: x@y.example Corp");
        assertThat(EmailRenderer.clean("a".repeat(300))).hasSize(255);
        assertThat(EmailRenderer.clean(null)).isEmpty();
        assertThat(EmailRenderer.clean("tab\there\u0007")).isEqualTo("tabhere");
    }

    // ------------------------------------------------------------ checks (OB-R08, A28, F2)

    @Test
    void selectsDistinctValidAgentsUpToTheLimit() {
        List<Agent> agents = new ArrayList<>();
        for (int i = 0; i < 22; i++) {
            agents.add(new Agent("Agent-" + i + ".example", "z" + i, CredentialStatus.VALID));
        }
        agents.add(new Agent("agent-0.example", "z0b", CredentialStatus.VALID));
        var selection = CheckEvaluator.selectAgents(agents, 20);
        assertThat(selection.toAsk()).hasSize(20).first().isEqualTo("agent-0.example");
        assertThat(selection.anyNotAsked()).isTrue();

        var two = CheckEvaluator.selectAgents(List.of(new Agent("a.example", "z1", CredentialStatus.VALID),
                new Agent("b.example", "z2", CredentialStatus.SUSPENDED)), 20);
        assertThat(two.toAsk()).containsExactly("a.example");
        assertThat(two.anyNotAsked()).isTrue();
    }

    @Test
    void contractOutcomes() {
        var sel = new CheckEvaluator.AgentSelection(List.of("a.example", "b.example"), false);
        assertThat(CheckEvaluator.contractOutcome(true, sel,
                Map.of("a.example", new AgentAnswer(0), "b.example", new AgentAnswer(0)), true).outcome())
                .isEqualTo(Outcome.PASSED);
        CheckOutcome failed = CheckEvaluator.contractOutcome(true, sel,
                Map.of("a.example", new AgentAnswer(2), "b.example", new AgentAnswer(1)), true);
        assertThat(failed.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(failed.activeCount()).isEqualTo(3);
        assertThat(CheckEvaluator.contractOutcome(true, sel,
                Map.of("a.example", new AgentAnswer(0), "b.example", AgentAnswer.notPossible()), true).outcome())
                .isEqualTo(Outcome.NOT_POSSIBLE);
        assertThat(CheckEvaluator.contractOutcome(false, null, Map.of(), false).outcome())
                .isEqualTo(Outcome.NOT_APPLICABLE);
        assertThat(CheckEvaluator.contractOutcome(false, null, Map.of(), true).outcome())
                .isEqualTo(Outcome.NOT_POSSIBLE);
        assertThat(CheckEvaluator.contractOutcome(false, null, Map.of(), null).outcome())
                .isEqualTo(Outcome.NOT_POSSIBLE);
    }

    @Test
    void resourceRulesAndStops() {
        assertThat(CheckEvaluator.resourceCheckApplies(EnumSet.of(ParticipantRole.CONSUMER), true, true)).isFalse();
        assertThat(CheckEvaluator.resourceCheckApplies(Set.of(), false, false)).isFalse();
        assertThat(CheckEvaluator.resourceCheckApplies(EnumSet.of(ParticipantRole.PROVIDER), false, true)).isTrue();
        assertThat(CheckEvaluator.resourceOutcome(null).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
        assertThat(CheckEvaluator.resourceOutcome(0).outcome()).isEqualTo(Outcome.PASSED);
        assertThat(CheckEvaluator.resourceOutcome(4).activeCount()).isEqualTo(4);

        var notPossible = CheckOutcome.of(CheckType.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE);
        var failed = CheckOutcome.failed(CheckType.ACTIVE_RESOURCE_DESCRIPTIONS, 1);
        var na = CheckEvaluator.resourceNotApplicable();
        assertThat(CheckEvaluator.stopsOrdinary(List.of(notPossible, na))).isTrue();
        assertThat(CheckEvaluator.stopsForced(List.of(notPossible, na))).isFalse();
        assertThat(CheckEvaluator.forceable(List.of(notPossible, na))).isTrue();
        assertThat(CheckEvaluator.forceable(List.of(notPossible, failed))).isFalse();
        assertThat(CheckEvaluator.allPassed(List.of())).isFalse();
        assertThat(CheckEvaluator.allPassed(List.of(na))).isTrue();
        assertThatThrownBy(() -> new CheckOutcome(CheckType.ACTIVE_CONTRACTS, Outcome.FAILED, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(new CheckOutcome(CheckType.ACTIVE_CONTRACTS, Outcome.PASSED, 5).activeCount()).isNull();
    }

    @Test
    void problemTypesAreUrns() {
        for (ProblemType t : ProblemType.values()) {
            assertThat(t.uri()).startsWith(ProblemType.PREFIX);
            assertThat(t.uri().split(":")).hasSize(5);
        }
    }
}

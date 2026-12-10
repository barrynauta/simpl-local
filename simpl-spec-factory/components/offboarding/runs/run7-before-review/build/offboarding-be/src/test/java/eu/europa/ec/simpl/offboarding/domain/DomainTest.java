package eu.europa.ec.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.europa.ec.simpl.offboarding.domain.ContractCheckEvaluator.Plan;
import eu.europa.ec.simpl.offboarding.domain.Enums.CheckType;
import eu.europa.ec.simpl.offboarding.domain.Enums.CredentialStatus;
import eu.europa.ec.simpl.offboarding.domain.Enums.NotificationState;
import eu.europa.ec.simpl.offboarding.domain.Enums.Outcome;
import eu.europa.ec.simpl.offboarding.domain.Enums.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.Enums.RequestState;
import eu.europa.ec.simpl.offboarding.domain.Enums.Result;
import eu.europa.ec.simpl.offboarding.domain.ParticipantInfo.Agent;
import java.net.InetAddress;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DomainTest {
    private static final CheckOutcome PASSED = CheckOutcome.of(CheckType.ACTIVE_CONTRACTS, Outcome.PASSED);
    private static final CheckOutcome NA =
            CheckOutcome.of(CheckType.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_APPLICABLE);
    private static final CheckOutcome NP = CheckOutcome.of(CheckType.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE);
    private static final CheckOutcome FAILED = CheckOutcome.counted(CheckType.ACTIVE_RESOURCE_DESCRIPTIONS, 3);

    @Test
    void checkOutcomes() {
        assertThat(FAILED.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(FAILED.activeCount()).isEqualTo(3);
        assertThat(CheckOutcome.counted(CheckType.ACTIVE_CONTRACTS, 0)).isEqualTo(PASSED);
        assertThat(CheckOutcome.counted(CheckType.ACTIVE_CONTRACTS, 1).outcome())
                .isEqualTo(Outcome.FAILED);
        assertThat(new CheckOutcome(CheckType.ACTIVE_CONTRACTS, Outcome.PASSED, 5).activeCount())
                .isNull();
        assertThat(new CheckOutcome(CheckType.ACTIVE_CONTRACTS, Outcome.FAILED, 1).activeCount())
                .isEqualTo(1);
        assertThatThrownBy(() -> new CheckOutcome(CheckType.ACTIVE_CONTRACTS, Outcome.FAILED, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CheckOutcome(CheckType.ACTIVE_CONTRACTS, Outcome.FAILED, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(PASSED.passes()).isTrue();
        assertThat(NA.passes()).isTrue();
        assertThat(NP.passes()).isFalse();
        assertThat(FAILED.passes()).isFalse();
    }

    @Test
    void checksRules() {
        assertThat(Checks.allPass(List.of(PASSED, NA))).isTrue();
        assertThat(Checks.allPass(List.of(PASSED, NP))).isFalse();
        assertThat(Checks.anyFailed(List.of(PASSED, FAILED))).isTrue();
        assertThat(Checks.anyFailed(List.of(PASSED, NP))).isFalse();
        assertThat(Checks.forceable(List.of(NP, NA))).isTrue();
        assertThat(Checks.forceable(List.of(NP, FAILED))).isFalse();
        assertThat(Checks.forceable(List.of(PASSED, NA))).isFalse();
    }

    private static Agent agent(String host, CredentialStatus status) {
        return new Agent(host, "id-" + host, status);
    }

    @Test
    void contractPlan() {
        assertThat(ContractCheckEvaluator.plan(null, 5)).isEqualTo(new Plan(List.of(), false, true));
        assertThat(ContractCheckEvaluator.plan(List.of(), 5).noAgents()).isTrue();
        Plan plan = ContractCheckEvaluator.plan(
                List.of(
                        agent("A.example", CredentialStatus.VALID),
                        agent("a.example", CredentialStatus.VALID),
                        agent("b.example", CredentialStatus.REVOKED),
                        agent("b.example", CredentialStatus.VALID),
                        agent("c.example", CredentialStatus.VALID)),
                5);
        assertThat(plan.hostsToAsk()).containsExactly("a.example", "b.example", "c.example");
        assertThat(plan.someAgentNotAsked()).isFalse();
        assertThat(plan.noAgents()).isFalse();
        Plan limited = ContractCheckEvaluator.plan(
                List.of(agent("a.x", CredentialStatus.VALID), agent("b.x", CredentialStatus.VALID)), 1);
        assertThat(limited.hostsToAsk()).containsExactly("a.x");
        assertThat(limited.someAgentNotAsked()).isTrue();
        Plan exact = ContractCheckEvaluator.plan(
                List.of(agent("a.x", CredentialStatus.VALID), agent("b.x", CredentialStatus.VALID)), 2);
        assertThat(exact.someAgentNotAsked()).isFalse();
        Plan suspended = ContractCheckEvaluator.plan(
                List.of(agent("a.x", CredentialStatus.VALID), agent(null, CredentialStatus.SUSPENDED)), 5);
        assertThat(suspended.hostsToAsk()).containsExactly("a.x");
        assertThat(suspended.someAgentNotAsked()).isTrue();
    }

    @Test
    void contractCombine() {
        Plan two = new Plan(List.of("a", "b"), false, false);
        assertThat(ContractCheckEvaluator.combine(
                        two, List.of(AgentResult.counted("a", 1, 2), AgentResult.counted("b", 0, 1))))
                .isEqualTo(new CheckOutcome(CheckType.ACTIVE_CONTRACTS, Outcome.FAILED, 4));
        assertThat(ContractCheckEvaluator.combine(
                        two, List.of(AgentResult.counted("a", 0, 0), AgentResult.counted("b", 0, 0))))
                .isEqualTo(CheckOutcome.of(CheckType.ACTIVE_CONTRACTS, Outcome.PASSED));
        assertThat(ContractCheckEvaluator.combine(
                                two, List.of(AgentResult.counted("a", 5, 0), AgentResult.notPossible("b", "x")))
                        .outcome())
                .isEqualTo(Outcome.NOT_POSSIBLE);
        assertThat(ContractCheckEvaluator.combine(two, List.of(AgentResult.counted("a", 0, 0)))
                        .outcome())
                .isEqualTo(Outcome.NOT_POSSIBLE);
        assertThat(ContractCheckEvaluator.combine(
                                new Plan(List.of("a"), true, false), List.of(AgentResult.counted("a", 0, 0)))
                        .outcome())
                .isEqualTo(Outcome.NOT_POSSIBLE);
        assertThat(ContractCheckEvaluator.withoutAgents(true).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
        assertThat(ContractCheckEvaluator.withoutAgents(false).outcome()).isEqualTo(Outcome.NOT_APPLICABLE);
        AgentResult counted = AgentResult.counted("h", 2, 3);
        assertThat(counted.activeCount()).isEqualTo(5);
        assertThat(counted.possible()).isTrue();
        assertThat(counted.failure()).isNull();
        AgentResult failed = AgentResult.notPossible("h", "why");
        assertThat(failed.possible()).isFalse();
        assertThat(failed.activeCount()).isZero();
        assertThat(failed.failure()).isEqualTo("why");
    }

    @Test
    void addressPolicyHosts() {
        AddressPolicy policy = new AddressPolicy(List.of(" .Agents.Example ", "", "other.org"), List.of());
        assertThat(policy.hostAllowed("a.agents.example")).isTrue();
        assertThat(policy.hostAllowed("A.AGENTS.EXAMPLE")).isTrue();
        assertThat(policy.hostAllowed("x.other.org")).isTrue();
        assertThat(policy.hostAllowed(".agents.example")).isFalse();
        assertThat(policy.hostAllowed("other.org")).isFalse();
        assertThat(policy.hostAllowed("a.agents.example.evil")).isFalse();
        assertThat(policy.hostAllowed(null)).isFalse();
        assertThat(policy.hostAllowed(" ")).isFalse();
        assertThat(policy.hostAllowed("a".repeat(250) + ".other.org")).isFalse();
        assertThat(policy.hostAllowed("localhost")).isFalse();
        assertThat(policy.hostAllowed("10.0.0.1")).isFalse();
        assertThat(policy.hostAllowed("::1")).isFalse();
        assertThat(policy.hostAllowed("a_b.other.org")).isFalse();
        assertThat(new AddressPolicy(List.of(), List.of()).hostAllowed("a.other.org"))
                .isFalse();
        String max = "a".repeat(243) + ".other.org";
        assertThat(max).hasSize(253);
        assertThat(policy.hostAllowed(max)).isTrue();
    }

    @Test
    void addressPolicyRanges() throws Exception {
        AddressPolicy policy = new AddressPolicy(
                List.of("x.org"), List.of("203.0.113.0/24", " ", "198.51.100.7", "2001:db8::/33", "192.0.2.128/25"));
        assertThat(policy.addressAllowed(InetAddress.getByName("127.0.0.1"))).isFalse();
        assertThat(policy.addressAllowed(InetAddress.getByName("169.254.1.1"))).isFalse();
        assertThat(policy.addressAllowed(InetAddress.getByName("0.0.0.0"))).isFalse();
        assertThat(policy.addressAllowed(InetAddress.getByName("10.1.2.3"))).isFalse();
        assertThat(policy.addressAllowed(InetAddress.getByName("224.0.0.1"))).isFalse();
        assertThat(policy.addressAllowed(InetAddress.getByName("203.0.113.9"))).isFalse();
        assertThat(policy.addressAllowed(InetAddress.getByName("203.0.114.9"))).isTrue();
        assertThat(policy.addressAllowed(InetAddress.getByName("198.51.100.7"))).isFalse();
        assertThat(policy.addressAllowed(InetAddress.getByName("198.51.100.8"))).isTrue();
        assertThat(policy.addressAllowed(InetAddress.getByName("2001:db8::1"))).isFalse();
        assertThat(policy.addressAllowed(InetAddress.getByName("2001:db8:8000::1")))
                .isTrue();
        assertThat(policy.addressAllowed(InetAddress.getByName("192.0.2.200"))).isFalse();
        assertThat(policy.addressAllowed(InetAddress.getByName("192.0.2.100"))).isTrue();
        assertThat(policy.addressAllowed(InetAddress.getByName("8.8.8.8"))).isTrue();
        assertThatThrownBy(() -> new AddressPolicy(List.of(), List.of("1.2.3.4/x")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("1.2.3.4/x");
        assertThatThrownBy(() -> new AddressPolicy(List.of(), List.of("no such host.invalid/8")))
                .isInstanceOf(IllegalArgumentException.class);
        AddressPolicy.Cidr cidr = AddressPolicy.Cidr.parse("10.0.0.0/8");
        assertThat(cidr.prefix()).isEqualTo(8);
        assertThat(cidr.contains(InetAddress.getByName("10.255.0.1"))).isTrue();
        assertThat(cidr.contains(InetAddress.getByName("11.0.0.1"))).isFalse();
        assertThat(cidr.contains(InetAddress.getByName("::1"))).isFalse();
        assertThat(AddressPolicy.Cidr.parse("1.2.3.4").prefix()).isEqualTo(32);
        assertThat(AddressPolicy.Cidr.parse("0.0.0.0/0").contains(InetAddress.getByName("9.9.9.9")))
                .isTrue();
    }

    @Test
    void credentialId() throws Exception {
        byte[] key = {1, 2, 3};
        String id = CredentialIdFunction.ofPublicKey(key);
        assertThat(id).startsWith("z");
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(key);
        byte[] multihash = new byte[34];
        multihash[0] = 0x12;
        multihash[1] = 0x20;
        System.arraycopy(digest, 0, multihash, 2, 32);
        assertThat(id).isEqualTo("z" + CredentialIdFunction.base58(multihash));
        assertThat(id.substring(1)).startsWith("Qm");
        assertThat(CredentialIdFunction.base58(new byte[] {0, 0, 1})).isEqualTo("112");
        assertThat(CredentialIdFunction.base58(new byte[] {57})).isEqualTo("z");
        assertThat(CredentialIdFunction.base58(new byte[] {58})).isEqualTo("21");
        assertThat(CredentialIdFunction.base58(new byte[] {0})).isEqualTo("1");
        assertThat(CredentialIdFunction.base58(new byte[0])).isEmpty();
        assertThat(CredentialIdFunction.base58("hello world".getBytes())).isEqualTo("StV1DL6CwTryKyV");
        java.security.cert.X509Certificate cert = eu.europa.ec.simpl.offboarding.support.TestPki.get().client;
        assertThat(CredentialIdFunction.of(cert))
                .isEqualTo(CredentialIdFunction.ofPublicKey(cert.getPublicKey().getEncoded()));
    }

    @Test
    void emailRenderer() {
        EmailRenderer renderer =
                new EmailRenderer("Space\r\nX", "Authority", "contact@example.org", ZoneId.of("Europe/Brussels"));
        UUID pid = UUID.fromString("00000000-0000-0000-0000-000000000001");
        EmailRenderer.Email email =
                renderer.render("ACME\nCorp", pid.toString(), "ref-1", Instant.parse("2026-03-31T23:30:00Z"));
        assertThat(email.subject()).isEqualTo("ACME Corp has been offboarded from the data space Space X");
        assertThat(email.body())
                .startsWith(
                        "Dear representative of ACME Corp,\n\nOn 1 April 2026, the governance authority Authority offboarded ACME Corp (participant id "
                                + pid + ")");
        assertThat(email.body()).contains("contact the governance authority at contact@example.org.");
        assertThat(email.body())
                .endsWith("Reference: ref-1. This message was sent automatically; please do not reply to it.");
        assertThat(email.body().split("\n\n")).hasSize(EmailRenderer.BODY.size());
        assertThat(email.body()).doesNotContain("{");
        assertThat(EmailRenderer.clean(null)).isEmpty();
        assertThat(EmailRenderer.clean("  a\u0007b  ")).isEqualTo("a b");
        assertThat(EmailRenderer.clean("x".repeat(255))).hasSize(255);
        assertThat(EmailRenderer.clean("x".repeat(300))).hasSize(255);
        String emoji = "😀".repeat(300);
        assertThat(EmailRenderer.clean(emoji)
                        .codePointCount(0, EmailRenderer.clean(emoji).length()))
                .isEqualTo(255);
        assertThat(EmailRenderer.clean("😀".repeat(255))).isEqualTo("😀".repeat(255));
    }

    @Test
    void expiry() {
        ZoneId zone = ZoneId.of("Europe/Brussels");
        ExpiryCalculator calc = new ExpiryCalculator(zone, 3, null);
        // Monday 10:00 local, plus 3 working days is Thursday 10:00
        assertThat(calc.expiresAt(Instant.parse("2026-06-01T08:00:00Z")))
                .isEqualTo(Instant.parse("2026-06-04T08:00:00Z"));
        // Thursday 10:00 local is Tuesday 10:00
        assertThat(calc.expiresAt(Instant.parse("2026-06-04T08:00:00Z")))
                .isEqualTo(Instant.parse("2026-06-09T08:00:00Z"));
        // Friday is Wednesday
        assertThat(calc.expiresAt(Instant.parse("2026-06-05T08:00:00Z")))
                .isEqualTo(Instant.parse("2026-06-10T08:00:00Z"));
        // Saturday counts from Monday 00:00: Thursday 00:00 local
        assertThat(calc.expiresAt(Instant.parse("2026-06-06T12:00:00Z")))
                .isEqualTo(Instant.parse("2026-06-10T22:00:00Z"));
        // Sunday too
        assertThat(calc.expiresAt(Instant.parse("2026-06-07T12:00:00Z")))
                .isEqualTo(Instant.parse("2026-06-10T22:00:00Z"));
        assertThat(new ExpiryCalculator(zone, 1, null).expiresAt(Instant.parse("2026-06-05T08:00:00Z")))
                .isEqualTo(Instant.parse("2026-06-08T08:00:00Z"));
        assertThat(new ExpiryCalculator(zone, 3, Duration.ofMinutes(5))
                        .expiresAt(Instant.parse("2026-06-06T12:00:00Z")))
                .isEqualTo(Instant.parse("2026-06-06T12:05:00Z"));
        assertThatThrownBy(() -> new ExpiryCalculator(zone, 0, null)).isInstanceOf(IllegalArgumentException.class);
        assertThat(new ExpiryCalculator(zone, 1, null)).isNotNull();
        assertThat(ExpiryCalculator.isWeekend(java.time.LocalDate.of(2026, 6, 6)))
                .isTrue();
        assertThat(ExpiryCalculator.isWeekend(java.time.LocalDate.of(2026, 6, 7)))
                .isTrue();
        assertThat(ExpiryCalculator.isWeekend(java.time.LocalDate.of(2026, 6, 5)))
                .isFalse();
        assertThat(ExpiryCalculator.isWeekend(java.time.LocalDate.of(2026, 6, 8)))
                .isFalse();
    }

    @Test
    void forcedRequestState() {
        Instant expires = Instant.parse("2026-06-04T08:00:00Z");
        ForcedRequest pending = new ForcedRequest(
                UUID.randomUUID(),
                UUID.randomUUID(),
                RequestState.PENDING,
                "r",
                UUID.randomUUID(),
                "a",
                expires.minusSeconds(100),
                expires,
                null,
                null,
                null);
        assertThat(pending.at(expires.minusNanos(1000))).isSameAs(pending);
        ForcedRequest expired = pending.at(expires);
        assertThat(expired.state()).isEqualTo(RequestState.EXPIRED);
        assertThat(expired.id()).isEqualTo(pending.id());
        assertThat(expired.reason()).isEqualTo("r");
        assertThat(expired.expiresAt()).isEqualTo(expires);
        ForcedRequest cancelled = new ForcedRequest(
                pending.id(),
                pending.participantId(),
                RequestState.CANCELLED,
                "r",
                null,
                "a",
                null,
                expires,
                null,
                null,
                "b");
        assertThat(cancelled.at(expires.plusSeconds(10))).isSameAs(cancelled);
    }

    @Test
    void reasonRule() {
        assertThat(ReasonRule.check(null)).contains("required");
        assertThat(ReasonRule.check("x".repeat(19))).contains("20 to 2000");
        assertThat(ReasonRule.check("x".repeat(20))).isNull();
        assertThat(ReasonRule.check("x".repeat(2000))).isNull();
        assertThat(ReasonRule.check("x".repeat(2001))).contains("20 to 2000");
        assertThat(ReasonRule.check(" ".repeat(25))).contains("only spaces");
        assertThat(ReasonRule.check("😀".repeat(20))).isNull();
        assertThat(ReasonRule.check("😀".repeat(19))).isNotNull();
    }

    @Test
    void problemTypesAndRecords() {
        assertThat(ProblemType.INVALID_INPUT.uri()).isEqualTo("urn:problem-type:simpl:offboarding:invalidInput");
        assertThat(ProblemType.PAYLOAD_TOO_LARGE.status()).isEqualTo(413);
        assertThat(ProblemType.SAME_OPERATOR.title()).isEqualTo("Same operator");
        assertThat(ProblemType.DEPENDENCY_UNAVAILABLE.code()).isEqualTo("dependencyUnavailable");
        OffboardingException e = new OffboardingException(ProblemType.INVALID_STATE, "d", new RuntimeException("c"));
        assertThat(e.type()).isEqualTo(ProblemType.INVALID_STATE);
        assertThat(e.getCause()).hasMessage("c");
        assertThat(new OffboardingException(ProblemType.ACCESS_DENIED, "x").getMessage())
                .isEqualTo("x");

        ParticipantInfo info =
                new ParticipantInfo(UUID.randomUUID(), "o", null, false, ParticipantStatus.ACTIVE, null, null);
        assertThat(info.isProvider()).isFalse();
        assertThat(info.agentsOrEmpty()).isEmpty();
        ParticipantInfo provider = new ParticipantInfo(
                UUID.randomUUID(),
                "o",
                null,
                false,
                ParticipantStatus.ACTIVE,
                List.of("CONSUMER", "PROVIDER"),
                List.of(agent("a", CredentialStatus.VALID)));
        assertThat(provider.isProvider()).isTrue();
        assertThat(provider.agentsOrEmpty()).hasSize(1);
        assertThat(new ParticipantInfo(null, null, null, false, null, List.of("CONSUMER"), Collections.emptyList())
                        .isProvider())
                .isFalse();

        OffboardingRecord record = new OffboardingRecord(
                UUID.randomUUID(),
                null,
                "a",
                null,
                null,
                "r",
                Result.COMPLETED,
                List.of(),
                1,
                2,
                3,
                List.of("u"),
                4,
                NotificationState.QUEUED,
                Boolean.TRUE,
                null,
                "why");
        OffboardingRecord sent = record.withNotification(NotificationState.SENT);
        assertThat(sent.notification()).isEqualTo(NotificationState.SENT);
        assertThat(sent)
                .usingRecursiveComparison()
                .ignoringFields("notification")
                .isEqualTo(record);
        assertThat(new Credential("c", CredentialStatus.VALID).status()).isEqualTo(CredentialStatus.VALID);
    }
}

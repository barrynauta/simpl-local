package eu.simpl.offboarding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.simpl.offboarding.client.AgentClient;
import eu.simpl.offboarding.client.AgentClient.AddressPolicy;
import eu.simpl.offboarding.client.AgentClient.Answer;
import eu.simpl.offboarding.client.AgentClient.Kind;
import eu.simpl.offboarding.client.Http;
import eu.simpl.offboarding.client.Neighbours;
import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.ApiException;
import eu.simpl.offboarding.domain.CredentialIdFunction;
import eu.simpl.offboarding.domain.Domain.Check;
import eu.simpl.offboarding.domain.Domain.CheckOutcome;
import eu.simpl.offboarding.domain.Domain.CredentialStatus;
import eu.simpl.offboarding.domain.Domain.Outcome;
import eu.simpl.offboarding.domain.Domain.Participant;
import eu.simpl.offboarding.domain.Domain.ParticipantAgent;
import eu.simpl.offboarding.domain.Domain.ParticipantStatus;
import eu.simpl.offboarding.domain.WorkingDays;
import eu.simpl.offboarding.service.CheckRunner;
import eu.simpl.offboarding.service.EmailRenderer;
import java.net.InetAddress;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.Period;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class UnitTests {

    static OffboardingProperties props(List<Duration> waits) {
        return new OffboardingProperties(Duration.ofSeconds(10), waits, Duration.ofSeconds(30),
                Duration.ofSeconds(60), Duration.ofSeconds(120), 5, Duration.ofSeconds(60), 3, null,
                ZoneId.of("Europe/Brussels"), Period.ofYears(10), "Example Health Data Space",
                "Example Governance Authority", "support@ga.example", "http://idp", "http://cat", "http://onb",
                "http://ur", "http://token", "offboarding-be", "s", "identity-provider", List.of(".example"),
                List.of("127.0.0.0/8", "10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16", "169.254.0.0/16"),
                List.of("198.51.100.0/24"), 443, "/contract/v1/activeContractSummary", "k", "p", "t", "p", 21, 16384,
                "notifications");
    }

    // ---- D112 working days ----

    @Test
    void fridayTenPlusThreeWorkingDaysIsWednesdayTen() {
        Instant fri = Instant.parse("2026-12-04T09:00:00Z"); // 10:00 Brussels, Friday
        assertThat(WorkingDays.expiresAt(fri, 3, ZoneId.of("Europe/Brussels"), null))
                .isEqualTo(Instant.parse("2026-12-09T09:00:00Z"));
    }

    @Test
    void mondayPlusThreeIsThursdayAndFixedPeriodWins() {
        Instant mon = Instant.parse("2026-12-07T09:00:00Z");
        assertThat(WorkingDays.expiresAt(mon, 3, ZoneId.of("Europe/Brussels"), null))
                .isEqualTo(Instant.parse("2026-12-10T09:00:00Z"));
        assertThat(WorkingDays.expiresAt(mon, 3, ZoneId.of("Europe/Brussels"), Duration.ofSeconds(20)))
                .isEqualTo(mon.plusSeconds(20));
        Instant sat = Instant.parse("2026-12-05T09:00:00Z");
        assertThat(WorkingDays.expiresAt(sat, 3, ZoneId.of("Europe/Brussels"), null))
                .isEqualTo(Instant.parse("2026-12-09T09:00:00Z"));
    }

    // ---- D104 credentialId ----

    @Test
    void credentialIdIsZPlusBase58OfSha384() throws Exception {
        byte[] spki = {1, 2, 3};
        String id = CredentialIdFunction.ofPublicKey(spki);
        assertThat(id).startsWith("z").hasSizeBetween(60, 67);
        assertThat(id.substring(1)).matches("[1-9A-HJ-NP-Za-km-z]+");
        byte[] digest = MessageDigest.getInstance("SHA-384").digest(spki);
        assertThat(new java.math.BigInteger(1, decode58(id.substring(1)))).isEqualTo(new java.math.BigInteger(1,
                digest));
    }

    private static byte[] decode58(String s) {
        String alphabet = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
        java.math.BigInteger n = java.math.BigInteger.ZERO;
        for (char c : s.toCharArray()) {
            n = n.multiply(java.math.BigInteger.valueOf(58)).add(java.math.BigInteger.valueOf(alphabet.indexOf(c)));
        }
        return n.toByteArray();
    }

    // ---- AD-13 e-mail ----

    @Test
    void emailUsesGaTimeZoneDateAndCleansPlaceholders() {
        EmailRenderer r = new EmailRenderer(props(List.of()));
        UUID pid = UUID.randomUUID();
        UUID oid = UUID.randomUUID();
        EmailRenderer.Email e = r.render("ACME Corp\r\nBcc: x@evil.example", pid, oid,
                Instant.parse("2026-12-04T23:30:00Z"));
        assertThat(e.subject()).isEqualTo(
                "ACME CorpBcc: x@evil.example has been offboarded from the data space Example Health Data Space");
        assertThat(e.message()).contains("On 5 December 2026, the governance authority Example Governance Authority")
                .contains("support@ga.example").doesNotContain("{").endsWith("Reference: " + oid
                        + ". This message was sent automatically; please do not reply to it.");
        assertThat(e.subject()).doesNotContain("\r").doesNotContain("\n");
        String longName = "x".repeat(300);
        assertThat(r.render(longName, pid, oid, Instant.now()).subject()).startsWith("x".repeat(255) + " has");
    }

    // ---- AD-25 address policy ----

    @Test
    void addressPolicy() throws Exception {
        AddressPolicy p = new AddressPolicy(List.of(".example"), List.of("10.0.0.0/8", "fc00::/7"),
                List.of("198.51.100.0/24"));
        assertThat(p.hostAllowed("agent-a.example")).isTrue();
        assertThat(p.hostAllowed("agent-a.example.org")).isFalse();
        assertThat(p.hostAllowed("localhost")).isFalse();
        assertThat(p.hostAllowed("10.1.2.3")).isFalse();
        assertThat(p.hostAllowed("bad_host.example")).isFalse();
        assertThat(p.addressBlocked(InetAddress.getByName("127.0.0.1"))).isTrue();
        assertThat(p.addressBlocked(InetAddress.getByName("10.2.3.4"))).isTrue();
        assertThat(p.addressBlocked(InetAddress.getByName("198.51.100.7"))).isTrue();
        assertThat(p.addressBlocked(InetAddress.getByName("fd00::1"))).isTrue();
        assertThat(p.addressBlocked(InetAddress.getByName("198.18.0.5"))).isFalse();
    }

    // ---- check evaluation (AD-09, C3 to C7) ----

    static Participant participant(List<ParticipantAgent> agents, List<String> roles) {
        return new Participant(UUID.randomUUID(), "ACME", "legal@acme.example", false, ParticipantStatus.ACTIVE,
                roles, agents);
    }

    static ParticipantAgent agent(String host, CredentialStatus s) {
        return new ParticipantAgent(host, "z" + host, s);
    }

    CheckRunner runner(AgentClient agents, Neighbours n) {
        return new CheckRunner(agents, n, props(List.of(Duration.ofMillis(10), Duration.ofMillis(20))));
    }

    @Test
    void contractCheckSumsOverAgentsAndNotAskedAgentMakesItNotPossible() throws Exception {
        AgentClient agents = mock(AgentClient.class);
        Neighbours n = mock(Neighbours.class);
        when(agents.checkedAddress(any())).thenReturn(InetAddress.getByName("198.18.0.2"));
        when(agents.call(eq("agent-a.example"), any(), anySet(), anyLong())).thenReturn(new Answer(Kind.OK, 0, 0));
        when(agents.call(eq("agent-b.example"), any(), anySet(), anyLong())).thenReturn(new Answer(Kind.OK, 2, 0));
        Instant deadline = Instant.now().plusSeconds(5);
        List<CheckOutcome> out = runner(agents, n).run(participant(List.of(agent("agent-a.example",
                CredentialStatus.VALID), agent("agent-b.example", CredentialStatus.VALID)), List.of("CONSUMER")),
                false, deadline);
        assertThat(out).containsExactly(CheckOutcome.failed(Check.ACTIVE_CONTRACTS, 2),
                CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_APPLICABLE));
        out = runner(agents, n).run(participant(List.of(agent("agent-a.example", CredentialStatus.VALID),
                agent("agent-b.example", CredentialStatus.VALID), agent("agent-c.example", CredentialStatus.SUSPENDED)),
                List.of("CONSUMER")), false, deadline);
        assertThat(out.get(0)).isEqualTo(CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE));
        verify(agents, never()).call(eq("agent-c.example"), any(), anySet(), anyLong());
    }

    @Test
    void noAgentGivesNotApplicableOnlyWhenNeverHeldACredential() {
        CheckRunner r = runner(mock(AgentClient.class), mock(Neighbours.class));
        Instant d = Instant.now().plusSeconds(5);
        assertThat(r.run(participant(List.of(), List.of("PROVIDER")), true, d)).containsExactly(
                CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_APPLICABLE),
                CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_APPLICABLE));
        assertThat(r.run(participant(List.of(), List.of("CONSUMER")), false, d).get(0).outcome())
                .isEqualTo(Outcome.NOT_POSSIBLE);
        assertThat(r.run(participant(List.of(agent("agent-a.example", CredentialStatus.REVOKED)),
                List.of("CONSUMER")), false, d).get(0).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
    }

    @Test
    void transientIsRetriedTwiceOtherFailuresNotAndAddressRefusalNeverCalls() throws Exception {
        AgentClient agents = mock(AgentClient.class);
        when(agents.checkedAddress("agent-a.example")).thenReturn(InetAddress.getByName("198.18.0.2"));
        when(agents.checkedAddress("agent-b.example")).thenReturn(InetAddress.getByName("198.18.0.2"));
        when(agents.checkedAddress("agent-private.example")).thenReturn(null);
        when(agents.call(eq("agent-a.example"), any(), anySet(), anyLong())).thenReturn(new Answer(Kind.TRANSIENT,
                0, 0));
        when(agents.call(eq("agent-b.example"), any(), anySet(), anyLong())).thenReturn(new Answer(Kind.FAILED, 0,
                0));
        CheckRunner r = runner(agents, mock(Neighbours.class));
        Instant d = Instant.now().plusSeconds(5);
        assertThat(r.run(participant(List.of(agent("agent-a.example", CredentialStatus.VALID)), List.of("CONSUMER")),
                false, d).get(0).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
        verify(agents, times(3)).call(eq("agent-a.example"), any(), anySet(), anyLong());
        r.run(participant(List.of(agent("agent-b.example", CredentialStatus.VALID)), List.of("CONSUMER")), false, d);
        verify(agents, times(1)).call(eq("agent-b.example"), any(), anySet(), anyLong());
        r.run(participant(List.of(agent("agent-private.example", CredentialStatus.VALID)), List.of("CONSUMER")),
                false, d);
        verify(agents, never()).call(eq("agent-private.example"), any(), anySet(), anyLong());
    }

    @Test
    void circuitBreakerOpensAfterFiveFailedCalls() throws Exception {
        AgentClient agents = mock(AgentClient.class);
        when(agents.checkedAddress(any())).thenReturn(InetAddress.getByName("198.18.0.2"));
        when(agents.call(any(), any(), anySet(), anyLong())).thenReturn(new Answer(Kind.FAILED, 0, 0));
        CheckRunner r = runner(agents, mock(Neighbours.class));
        Participant p = participant(List.of(agent("agent-q.example", CredentialStatus.VALID)), List.of("CONSUMER"));
        for (int i = 0; i < 7; i++) {
            r.run(p, false, Instant.now().plusSeconds(5));
        }
        verify(agents, times(5)).call(any(), any(), anySet(), anyLong());
    }

    @Test
    void catalogueCountsAndRefusesBadBodies() {
        Neighbours n = mock(Neighbours.class);
        JsonMapper m = JsonMapper.builder().build();
        Participant p = participant(List.of(), List.of("PROVIDER"));
        when(n.catalogueSummary(eq(p.id()), any())).thenReturn(new Http.Resp(200, m.readTree(
                "{\"participantId\":\"" + p.id() + "\",\"active\":3,\"countedAt\":\"2026-12-04T10:00:00Z\"}"), false),
                new Http.Resp(409, null, false),
                new Http.Resp(200, m.readTree("{\"participantId\":\"" + p.id() + "\",\"active\":-1,"
                        + "\"countedAt\":\"2026-12-04T10:00:00Z\"}"), false));
        CheckRunner r = runner(mock(AgentClient.class), n);
        Instant d = Instant.now().plusSeconds(5);
        assertThat(r.run(p, false, d).get(1)).isEqualTo(CheckOutcome.failed(Check.ACTIVE_RESOURCE_DESCRIPTIONS, 3));
        assertThat(r.run(p, false, d).get(1).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
        assertThat(r.run(p, false, d).get(1).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
    }

    @Test
    void apiExceptionCarriesStatusAndType() {
        assertThat(ApiException.sameOperator("x").status()).isEqualTo(409);
        assertThatThrownBy(() -> {
            throw ApiException.inUse("busy");
        }).hasMessage("busy");
    }
}

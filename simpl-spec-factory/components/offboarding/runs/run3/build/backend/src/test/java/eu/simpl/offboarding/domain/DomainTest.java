package eu.simpl.offboarding.domain;

import eu.simpl.offboarding.domain.Model.Agent;
import eu.simpl.offboarding.domain.Model.Check;
import eu.simpl.offboarding.domain.Model.CheckOutcome;
import eu.simpl.offboarding.domain.Model.Outcome;
import eu.simpl.offboarding.domain.Model.Result;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DomainTest {
    private static final ZoneId BRUSSELS = ZoneId.of("Europe/Brussels");

    private static Agent agent(String host, String status) {
        return new Agent(host, "z" + host, status);
    }

    @Test
    void contractCheckPassesWhenEveryAgentReportsZero() {
        ContractCheck.Plan plan = ContractCheck.plan(List.of(agent("a.example", "VALID")), 20);
        assertEquals(List.of("a.example"), plan.hostsToAsk());
        assertEquals(Outcome.PASSED, ContractCheck.evaluate(plan, Map.of("a.example", 0)).outcome());
    }

    @Test
    void contractCheckSumsOverAgents() {
        ContractCheck.Plan plan = ContractCheck.plan(List.of(agent("a.example", "VALID"), agent("b.example", "VALID")), 20);
        CheckOutcome o = ContractCheck.evaluate(plan, Map.of("a.example", 0, "b.example", 2));
        assertEquals(Outcome.FAILED, o.outcome());
        assertEquals(2, o.activeCount());
    }

    @Test
    void agentNotAskedMakesCheckNotPossibleWithoutCount() {
        ContractCheck.Plan plan = ContractCheck.plan(List.of(agent("a.example", "VALID"), agent("b.example", "VALID"),
                agent("c.example", "SUSPENDED")), 20);
        assertTrue(plan.incomplete());
        assertEquals(List.of("a.example", "b.example"), plan.hostsToAsk());
        CheckOutcome o = ContractCheck.evaluate(plan, Map.of("a.example", 0, "b.example", 2));
        assertEquals(Outcome.NOT_POSSIBLE, o.outcome());
        assertNull(o.activeCount());
    }

    @Test
    void unansweredAgentWithActiveOtherIsNotPossible() {
        ContractCheck.Plan plan = ContractCheck.plan(List.of(agent("a.example", "VALID"), agent("b.example", "VALID")), 20);
        Map<String, Integer> results = new HashMap<>();
        results.put("a.example", 1);
        results.put("b.example", null);
        assertEquals(Outcome.NOT_POSSIBLE, ContractCheck.evaluate(plan, results).outcome());
    }

    @Test
    void atMostTwentyAgentsAreAsked() {
        List<Agent> agents = new ArrayList<>();
        for (int i = 1; i <= 21; i++) {
            agents.add(agent("agent-" + i + ".example", "VALID"));
        }
        ContractCheck.Plan plan = ContractCheck.plan(agents, 20);
        assertEquals(20, plan.hostsToAsk().size());
        assertEquals("agent-1.example", plan.hostsToAsk().get(0));
        assertTrue(plan.incomplete());
        Map<String, Integer> zero = new HashMap<>();
        plan.hostsToAsk().forEach(h -> zero.put(h, 0));
        assertEquals(Outcome.NOT_POSSIBLE, ContractCheck.evaluate(plan, zero).outcome());
    }

    @Test
    void sameHostValidAndRevokedIsAskedOnce() {
        ContractCheck.Plan plan = ContractCheck.plan(List.of(agent("A.example", "REVOKED"), agent("a.example", "VALID")), 20);
        assertFalse(plan.incomplete());
        assertEquals(List.of("a.example"), plan.hostsToAsk());
    }

    @Test
    void resourceDescriptionOutcomes() {
        assertEquals(Outcome.PASSED, ContractCheck.resourceDescriptions(0).outcome());
        assertEquals(3, ContractCheck.resourceDescriptions(3).activeCount());
        assertEquals(Outcome.NOT_POSSIBLE, ContractCheck.resourceDescriptions(null).outcome());
    }

    @Test
    void checkOutcomeKeepsCountOnlyWhenFailed() {
        assertNull(new CheckOutcome(Check.ACTIVE_CONTRACTS, Outcome.PASSED, 4).activeCount());
        assertThrows(IllegalArgumentException.class, () -> new CheckOutcome(Check.ACTIVE_CONTRACTS, Outcome.FAILED, 0));
        assertThrows(IllegalArgumentException.class, () -> new CheckOutcome(Check.ACTIVE_CONTRACTS, Outcome.FAILED, null));
    }

    @Test
    void onlyNotPossibleStopsCanBeForced() {
        List<CheckOutcome> np = List.of(CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE),
                CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_APPLICABLE));
        assertTrue(Model.forceable(Result.STOPPED, np));
        assertFalse(Model.forceable(Result.INTERRUPTED, np));
        List<CheckOutcome> failed = List.of(CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE),
                CheckOutcome.failed(Check.ACTIVE_RESOURCE_DESCRIPTIONS, 1));
        assertFalse(Model.forceable(Result.STOPPED, failed));
        assertFalse(Model.forceable(Result.STOPPED, List.of(CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.PASSED))));
        assertTrue(Model.anyStops(np));
        assertFalse(Model.anyFailed(np));
    }

    @Test
    void fridayRequestExpiresWednesdaySameTime() {
        Instant fri = Instant.parse("2026-12-04T09:00:00Z");
        assertEquals(Instant.parse("2026-12-09T09:00:00Z"), WorkingDayExpiry.expiresAt(fri, BRUSSELS, 3, null));
    }

    @Test
    void saturdayRequestCountsFromMonday() {
        Instant sat = Instant.parse("2026-12-05T09:00:00Z");
        assertEquals(Instant.parse("2026-12-09T23:00:00Z"), WorkingDayExpiry.expiresAt(sat, BRUSSELS, 3, null));
        Instant sun = Instant.parse("2026-12-06T22:30:00Z");
        assertEquals(Instant.parse("2026-12-09T23:00:00Z"), WorkingDayExpiry.expiresAt(sun, BRUSSELS, 3, null));
    }

    @Test
    void summerTimeEndKeepsLocalTime() {
        Instant fri = Instant.parse("2026-10-23T12:00:00Z");
        assertEquals(Instant.parse("2026-10-28T13:00:00Z"), WorkingDayExpiry.expiresAt(fri, BRUSSELS, 3, null));
    }

    @Test
    void mondayRequestExpiresThursday() {
        Instant mon = Instant.parse("2026-12-07T08:00:00Z");
        assertEquals(Instant.parse("2026-12-10T08:00:00Z"), WorkingDayExpiry.expiresAt(mon, BRUSSELS, 3, null));
    }

    @Test
    void fixedPeriodWins() {
        Instant now = Instant.parse("2026-12-05T09:00:00Z");
        assertEquals(now.plusSeconds(20), WorkingDayExpiry.expiresAt(now, BRUSSELS, 3, Duration.ofSeconds(20)));
    }

    @Test
    void credentialIdIsSha256MultihashInBase58() {
        String id = CredentialIdFunction.of("hello".getBytes(StandardCharsets.UTF_8));
        assertEquals("zQmRN6wdp1S2A5EtjW9A3M1vKSBuQQGcgvuhoMUoEz4iiT5", id);
        assertTrue(id.length() <= 48);
        assertEquals("11", CredentialIdFunction.base58(new byte[]{0, 0}));
        assertEquals("2", CredentialIdFunction.base58(new byte[]{1}));
    }

    @Test
    void reasonRules() {
        assertNull(TextRules.reasonProblem("x".repeat(20)));
        assertNull(TextRules.reasonProblem("x".repeat(2000)));
        assertTrue(TextRules.reasonProblem("x".repeat(19)).contains("20 to 2000"));
        assertTrue(TextRules.reasonProblem("x".repeat(2001)).contains("20 to 2000"));
        assertTrue(TextRules.reasonProblem(" ".repeat(30)).contains("spaces"));
        assertTrue(TextRules.reasonProblem(null).contains("required"));
    }

    @Test
    void correlationIdRules() {
        assertTrue(TextRules.validCorrelationId("abc-123"));
        assertTrue(TextRules.validCorrelationId("a".repeat(64)));
        assertFalse(TextRules.validCorrelationId("a".repeat(65)));
        assertFalse(TextRules.validCorrelationId("a b"));
        assertFalse(TextRules.validCorrelationId(""));
        assertFalse(TextRules.validCorrelationId(null));
    }

    @Test
    void acceptRules() {
        assertTrue(TextRules.acceptable(null));
        assertTrue(TextRules.acceptable("*/*"));
        assertTrue(TextRules.acceptable("text/html, application/json;q=0.5"));
        assertTrue(TextRules.acceptable("application/problem+json"));
        assertTrue(TextRules.acceptable("application/*"));
        assertFalse(TextRules.acceptable("text/html"));
        assertFalse(TextRules.acceptable("application/json;q=0"));
        assertFalse(TextRules.acceptable("application/xml"));
        assertTrue(TextRules.acceptable("application/json;q=x"));
    }

    @Test
    void cleanRemovesControlCharactersAndCuts() {
        assertEquals("ACME CorpBcc: x@evil.example", TextRules.clean("ACME Corp\r\nBcc: x@evil.example"));
        assertEquals(255, TextRules.clean("y".repeat(300)).length());
        assertEquals("", TextRules.clean(null));
    }

    @Test
    void addressPolicy() throws Exception {
        AddressPolicy p = new AddressPolicy(List.of(".example"), List.of("10.0.0.0/8", "172.16.0.0/12", "fc00::/7",
                "198.18.9.0/24"));
        assertTrue(p.hostAllowed("agent-01.example"));
        assertFalse(p.hostAllowed("agent.other.org"));
        assertFalse(p.hostAllowed("example"));
        assertFalse(p.hostAllowed("10.0.0.1"));
        assertFalse(p.hostAllowed("localhost"));
        assertFalse(p.hostAllowed(null));
        assertFalse(p.hostAllowed("bad_host.example"));
        assertFalse(p.addressAllowed(InetAddress.getByName("127.0.0.1")));
        assertFalse(p.addressAllowed(InetAddress.getByName("169.254.1.1")));
        assertFalse(p.addressAllowed(InetAddress.getByName("10.1.2.3")));
        assertFalse(p.addressAllowed(InetAddress.getByName("172.31.83.4")));
        assertFalse(p.addressAllowed(InetAddress.getByName("198.18.9.7")));
        assertFalse(p.addressAllowed(InetAddress.getByName("fd00::1")));
        assertTrue(p.addressAllowed(InetAddress.getByName("198.18.3.10")));
        assertTrue(p.addressAllowed(InetAddress.getByName("2001:db8::1")));
        assertFalse(AddressPolicy.Cidr.parse("10.0.0.0/8").contains(InetAddress.getByName("::1")));
        assertTrue(AddressPolicy.Cidr.parse("10.1.2.3").contains(InetAddress.getByName("10.1.2.3")));
        assertThrows(IllegalArgumentException.class, () -> AddressPolicy.Cidr.parse("nonsense/xx"));
    }

    @Test
    void emailRendering() {
        Map<String, String> texts = Map.of(
                "offb.email.subject", "{organization} has been offboarded from the data space {dataSpaceName}",
                "offb.email.body.greeting", "Dear representative of {organization},",
                "offb.email.body.what", "On {offboardedAt}, the governance authority {governanceAuthorityName} "
                        + "offboarded {organization} (participant id {participantId}) from the data space {dataSpaceName}.",
                "offb.email.body.effects", "Effects.",
                "offb.email.body.final", "Final.",
                "offb.email.body.contact", "Contact {governanceAuthorityContact}.",
                "offb.email.body.reference", "Reference: {offboardingId}.");
        EmailRenderer r = new EmailRenderer(texts, "Example Health Data Space", "Example Governance Authority",
                "support@ga.example", BRUSSELS);
        EmailRenderer.Email e = r.render("ACME Corp\r\nBcc: x@evil.example", "p1", "a1",
                Instant.parse("2026-12-04T23:30:00Z"));
        assertFalse(e.subject().contains("\n"));
        assertTrue(e.message().contains("On 5 December 2026, the governance authority Example Governance Authority"));
        assertTrue(e.message().endsWith("Reference: a1."));
        assertTrue(e.message().contains("\n\nEffects.\n\nFinal.\n\nContact support@ga.example."));
        assertFalse(e.message().contains("{"));
        assertEquals("", EmailRenderer.fill(null, Map.of()));
    }
}

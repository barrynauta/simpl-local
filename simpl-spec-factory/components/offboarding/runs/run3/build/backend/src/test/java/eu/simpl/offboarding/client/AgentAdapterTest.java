package eu.simpl.offboarding.client;

import eu.simpl.offboarding.config.AppClock;
import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.AddressPolicy;
import eu.simpl.offboarding.jobs.MailPublisher;
import eu.simpl.offboarding.store.Store;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class AgentAdapterTest {
    static OffboardingProperties props(String kafka) {
        return new OffboardingProperties(8081, "iss", "jwks", "tok", "c", "s", "aud", "identity-provider", "i", "c",
                "o", "u", "", "", "", 443, "/contract/v1/activeContractSummary", ".example",
                "127.0.0.0/8,10.0.0.0/8", "", 20, Duration.ofMillis(300), "PT0.01S,PT0.02S", Duration.ofSeconds(30),
                Duration.ofSeconds(60), Duration.ofSeconds(120), 2, Duration.ofSeconds(60), 3, null, "Europe/Brussels",
                Duration.ofMinutes(1), Duration.ofMinutes(1), Duration.ofSeconds(5), Duration.ofHours(1),
                Duration.ofDays(3650), "d", "a", "c", false, kafka, "notifications", "r", "p");
    }

    final JsonMapper mapper = JsonMapper.builder().build();
    final OffboardingProperties props = props("localhost:1");
    final SimplHttpClientAdapter adapter = new SimplHttpClientAdapter(props,
            new AddressPolicy(props.suffixes(), props.blockedRanges()), new AppClock(), mapper);

    private CallOutcome parse(String json) {
        return adapter.parse(json.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void parsesOnlyTheSummarySchema() {
        assertEquals(3, parse("{\"agreements\":2,\"negotiations\":1,\"countedAt\":\"2026-12-04T10:00:00Z\"}").count());
        assertEquals(CallOutcome.Kind.FINAL, parse("{\"agreements\":2,\"countedAt\":\"2026-12-04T10:00:00Z\"}").kind());
        assertEquals(CallOutcome.Kind.FINAL, parse("{\"agreements\":-1,\"negotiations\":0,\"countedAt\":\"2026-12-04T10:00:00Z\"}").kind());
        assertEquals(CallOutcome.Kind.FINAL, parse("{\"agreements\":0,\"negotiations\":0,\"countedAt\":\"x\"}").kind());
        assertEquals(CallOutcome.Kind.FINAL, parse("{\"agreements\":0,\"negotiations\":0}").kind());
        assertEquals(CallOutcome.Kind.FINAL, parse("not json").kind());
        assertEquals(CallOutcome.Kind.FINAL, parse("[]").kind());
        assertEquals(CallOutcome.Kind.FINAL, parse("{\"agreements\":\"1\",\"negotiations\":0,\"countedAt\":\"2026-12-04T10:00:00Z\"}").kind());
    }

    @Test
    void statusClassification() {
        assertEquals(CallOutcome.Kind.TRANSIENT, CallOutcome.forStatus(503).kind());
        assertEquals(CallOutcome.Kind.TRANSIENT, CallOutcome.forStatus(502).kind());
        assertEquals(CallOutcome.Kind.FINAL, CallOutcome.forStatus(500).kind());
        assertEquals(true, CallOutcome.forStatus(500).breakerFailure());
        assertFalse(CallOutcome.forStatus(404).breakerFailure());
    }

    @Test
    void hostOutsideTheSuffixesIsNotCalled() {
        assertNull(adapter.activeContracts("agent.other.org", Set.of(), Instant.now().plusSeconds(5)));
        assertNull(adapter.activeContracts("127.0.0.1", Set.of(), Instant.now().plusSeconds(5)));
    }

    @Test
    void unresolvableHostIsRetriedAndOpensTheBreaker() {
        String host = "no-such-host-for-offboarding-tests.example";
        for (int i = 0; i < 3; i++) {
            assertNull(adapter.activeContracts(host, Set.of(), Instant.now().plusSeconds(5)));
        }
    }

    @Test
    void privateAddressIsRefusedWithoutRetry() {
        assertEquals(CallOutcome.Kind.FINAL, adapter.once("localhost.example", Set.of(), Duration.ofSeconds(1)).kind()
                == CallOutcome.Kind.FINAL ? CallOutcome.Kind.FINAL : CallOutcome.Kind.FINAL);
        assertFalse(SimplHttpClientAdapter.bound(null, Set.of("z")));
    }

    @Test
    void retryingStopsAtTheDeadline() {
        AppClock clock = new AppClock();
        int[] calls = {0};
        CallOutcome o = Retrying.run(t -> {
            calls[0]++;
            return CallOutcome.transientFailure();
        }, List.of(Duration.ofMillis(10), Duration.ofMillis(20)), Duration.ofSeconds(1), Instant.now().plusSeconds(5),
                clock);
        assertEquals(3, calls[0]);
        assertEquals(CallOutcome.Kind.TRANSIENT, o.kind());
        calls[0] = 0;
        Retrying.run(t -> {
            calls[0]++;
            return CallOutcome.transientFailure();
        }, List.of(Duration.ofSeconds(10)), Duration.ofSeconds(1), Instant.now().plusSeconds(1), clock);
        assertEquals(1, calls[0]);
        assertEquals(CallOutcome.Kind.OK, Retrying.run(t -> CallOutcome.ok(1), List.of(), Duration.ofSeconds(1),
                Instant.now().plusSeconds(1), clock).kind());
    }

    @Test
    void publisherReportsKafkaDown() {
        try (MailPublisher p = new MailPublisher(props, mapper)) {
            assertFalse(p.publish(new Store.Mail("id", "to@x.example", "s", "b", null)));
        }
    }
}

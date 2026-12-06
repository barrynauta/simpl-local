package eu.simpl.offboarding.client;

import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.offboarding.client.Neighbours.BodyRules;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class ClientRulesTest {

    @Test
    void retriesOnlyTransientOutcomesWithTheDecidedWaits() {
        List<Duration> slept = new ArrayList<>();
        AtomicInteger calls = new AtomicInteger();
        Calls.Outcome<Integer> out = Calls.withRetry(() -> calls.incrementAndGet() < 3
                ? new Calls.Transient<>("timeout") : new Calls.Ok<>(7),
                List.of(Duration.ofSeconds(1), Duration.ofSeconds(2)), null, slept::add);
        assertThat(out).isEqualTo(new Calls.Ok<>(7));
        assertThat(slept).containsExactly(Duration.ofSeconds(1), Duration.ofSeconds(2));

        calls.set(0);
        Calls.Outcome<Integer> permanent = Calls.withRetry(() -> {
            calls.incrementAndGet();
            return new Calls.Permanent<>("500");
        }, List.of(Duration.ofSeconds(1)), null, d -> { });
        assertThat(permanent).isInstanceOf(Calls.Permanent.class);
        assertThat(calls.get()).isEqualTo(1);

        Calls.Outcome<Integer> late = Calls.withRetry(() -> new Calls.Transient<>("x"),
                List.of(Duration.ofSeconds(5)), Instant.now().plusSeconds(1), d -> { });
        assertThat(late).isInstanceOf(Calls.Transient.class);
        assertThat(Calls.transientStatus(503)).isTrue();
        assertThat(Calls.transientStatus(500)).isFalse();
    }

    @Test
    void neighbourBodiesAreCheckedStrictly() {
        UUID id = UUID.randomUUID();
        assertThat(BodyRules.resourceSummary("{\"participantId\":\"" + id
                + "\",\"active\":2,\"countedAt\":\"2026-12-04T10:15:32Z\"}", id)).isEqualTo(2);
        assertThat(BodyRules.resourceSummary("{\"participantId\":\"" + UUID.randomUUID()
                + "\",\"active\":2,\"countedAt\":\"2026-12-04T10:15:32Z\"}", id)).isNull();
        assertThat(BodyRules.resourceSummary("{\"participantId\":\"" + id
                + "\",\"active\":-1,\"countedAt\":\"2026-12-04T10:15:32Z\"}", id)).isNull();
        assertThat(BodyRules.resourceSummary("not json", id)).isNull();
        assertThat(BodyRules.contractSummary(
                "{\"agreements\":1,\"negotiations\":2,\"countedAt\":\"2026-12-04T10:15:32Z\"}")).isEqualTo(3);
        assertThat(BodyRules.contractSummary("{\"agreements\":1,\"negotiations\":2}")).isNull();
        assertThat(BodyRules.contractSummary(
                "{\"agreements\":1.5,\"negotiations\":2,\"countedAt\":\"2026-12-04T10:15:32Z\"}")).isNull();
        assertThat(BodyRules.contractSummary(
                "{\"agreements\":1,\"negotiations\":2,\"countedAt\":\"yesterday\"}")).isNull();
        assertThat(BodyRules.tier1Users("{\"participantId\":\"x\",\"userIds\":[\"a\",\"b\"],\"recordedBy\":\"BACKFILL\"}"))
                .containsExactly("a", "b");
        assertThat(BodyRules.tier1Users("{\"userIds\":[1]}")).isNull();
        assertThat(BodyRules.tier1Users("[]")).isNull();
    }
}

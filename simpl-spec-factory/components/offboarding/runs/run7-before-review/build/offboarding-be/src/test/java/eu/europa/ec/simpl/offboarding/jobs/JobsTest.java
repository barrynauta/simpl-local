package eu.europa.ec.simpl.offboarding.jobs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.europa.ec.simpl.offboarding.observability.JobMetrics;
import eu.europa.ec.simpl.offboarding.service.DomainClock;
import eu.europa.ec.simpl.offboarding.service.RecoveryService;
import eu.europa.ec.simpl.offboarding.service.Stores;
import eu.europa.ec.simpl.offboarding.service.Stores.OutboxEntry;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.Period;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.MDC;
import org.springframework.kafka.core.KafkaTemplate;

class JobsTest {
    final Stores.Outbox outbox = mock(Stores.Outbox.class);

    @SuppressWarnings("unchecked")
    final KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);

    final JobMetrics metrics = mock(JobMetrics.class);
    final OutboxRelay relay = new OutboxRelay(outbox, kafka, "topic", metrics, Duration.ofMillis(200));

    static OutboxEntry entry(String correlation) {
        return new OutboxEntry(UUID.randomUUID(), UUID.randomUUID(), "a@b", "subj", "body", correlation);
    }

    @Test
    @SuppressWarnings("unchecked")
    void relayPublishesAndMarks() {
        OutboxEntry ok = entry("corr");
        OutboxEntry broken = entry(null);
        when(outbox.queued(any(), anyInt())).thenReturn(List.of(ok, broken), List.of());
        when(kafka.send(any(ProducerRecord.class)))
                .thenReturn(CompletableFuture.completedFuture(null))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("down")));
        assertThat(relay.runRound()).isEqualTo(1);
        verify(outbox).markSent(eq(ok.attemptId()), any());
        verify(outbox).markFailed(eq(broken.attemptId()), any());
        verify(metrics).failure(eq(OutboxRelay.JOB), eq(broken.attemptId().toString()), anyString());
        verify(metrics).items(OutboxRelay.JOB, 1);
        ArgumentCaptor<ProducerRecord<String, String>> sent = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafka, org.mockito.Mockito.times(2)).send(sent.capture());
        ProducerRecord<String, String> first = sent.getAllValues().get(0);
        assertThat(first.topic()).isEqualTo("topic");
        assertThat(first.key()).isEqualTo(ok.attemptId().toString());
        assertThat(first.value())
                .isEqualTo("{\"channel\":\"email\",\"to\":\"a@b\",\"subject\":\"subj\",\"message\":\"body\"}");
        assertThat(new String(first.headers().lastHeader("eventId").value(), StandardCharsets.UTF_8))
                .isEqualTo(ok.eventId().toString());
        assertThat(new String(first.headers().lastHeader("correlationId").value(), StandardCharsets.UTF_8))
                .isEqualTo("corr");
        assertThat(sent.getAllValues()
                        .get(1)
                        .headers()
                        .lastHeader("correlationId")
                        .value())
                .isEmpty();
        assertThat(first.headers().lastHeader("traceparent")).isNotNull();
    }

    @Test
    @SuppressWarnings("unchecked")
    void relayTimesOutAndHandlesInterrupts() {
        when(kafka.send(any(ProducerRecord.class))).thenReturn(new CompletableFuture<>());
        OutboxEntry slow = entry("c");
        assertThat(relay.publish(slow)).isFalse();
        verify(outbox).markFailed(eq(slow.attemptId()), any());
        OutboxEntry interrupted = entry("c");
        Thread.currentThread().interrupt();
        assertThat(relay.publish(interrupted)).isFalse();
        assertThat(Thread.interrupted()).isTrue();
        verify(outbox).markFailed(eq(interrupted.attemptId()), any());
    }

    @Test
    void jobsRunInTheirOwnContext() {
        Stores.ForcedRequests requests = mock(Stores.ForcedRequests.class);
        Stores.Retention retention = mock(Stores.Retention.class);
        RecoveryService recovery = mock(RecoveryService.class);
        OutboxRelay relayMock = mock(OutboxRelay.class);
        Instant now = Instant.parse("2026-06-01T00:00:00Z");
        DomainClock clock = new DomainClock(Clock.fixed(now, ZoneOffset.UTC), false);
        Jobs jobs = new Jobs(requests, retention, recovery, relayMock, clock, metrics, Period.ofYears(10));
        when(requests.expireDue(now)).thenReturn(2);
        when(retention.purge(Instant.parse("2016-06-01T00:00:00Z"))).thenReturn(5);
        jobs.expire();
        jobs.purge();
        jobs.recover();
        jobs.relay();
        verify(metrics).items("expiry", 2);
        verify(metrics).items("retention", 5);
        verify(recovery).runRound();
        verify(relayMock).runRound();
        when(recovery.runRound()).thenThrow(new IllegalStateException("store down"));
        jobs.recover();
        Jobs.withJobContext(() -> assertThat(MDC.get("correlationId")).isNotNull());
        assertThat(MDC.get("correlationId")).isNull();
    }

    @org.junit.jupiter.api.Test
    void jobLocksEndWithTheAttemptLock() throws Exception {
        // Q107 (run 7): a lock left after a crash or a store outage must not stop recovery and the relay for minutes
        for (String job : new String[] {"expire", "recover", "relay"}) {
            net.javacrumbs.shedlock.spring.annotation.SchedulerLock lock = Jobs.class
                    .getMethod(job)
                    .getAnnotation(net.javacrumbs.shedlock.spring.annotation.SchedulerLock.class);
            assertThat(lock.lockAtMostFor()).isEqualTo("${offboarding.lock-ttl}");
        }
    }
}

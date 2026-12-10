package eu.europa.ec.simpl.offboarding.observability;

import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.offboarding.domain.Enums.NotificationState;
import eu.europa.ec.simpl.offboarding.domain.Enums.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.Enums.Result;
import eu.europa.ec.simpl.offboarding.domain.OffboardingRecord;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class ObservabilityTest {
    final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    final List<org.apache.logging.log4j.message.Message> messages = new ArrayList<>();
    final List<Logger> attached = new ArrayList<>();
    AbstractAppender appender;

    void capture(Class<?> type) {
        if (appender == null) {
            appender = new AbstractAppender("capture", null, null, true, Property.EMPTY_ARRAY) {
                @Override
                public void append(org.apache.logging.log4j.core.LogEvent event) {
                    messages.add(event.getMessage());
                }
            };
            appender.start();
        }
        Logger logger = (Logger) LogManager.getLogger(type);
        logger.addAppender(appender);
        attached.add(logger);
    }

    @AfterEach
    void detach() {
        attached.forEach(l -> l.removeAppender(appender));
        SecurityContextHolder.clearContext();
    }

    @Test
    @SuppressWarnings("unchecked")
    void attemptLogCarriesTheRecoveredFlag() {
        // REG-002: the logged attempt record holds recovered=true
        capture(AttemptLog.class);
        UUID pid = UUID.randomUUID();
        OffboardingRecord record = new OffboardingRecord(
                UUID.randomUUID(),
                new OffboardingRecord.ParticipantState(pid, ParticipantStatus.OFFBOARDED),
                "op",
                Instant.parse("2026-01-01T00:00:00.123456Z"),
                Instant.parse("2026-01-01T00:00:01Z"),
                "r",
                Result.COMPLETED,
                List.of(),
                1,
                0,
                0,
                List.of(),
                0,
                NotificationState.QUEUED,
                Boolean.TRUE,
                null,
                null);
        new AttemptLog(registry).attempt(record);
        assertThat(registry.counter("offboarding_attempts_total", "result", "COMPLETED")
                        .count())
                .isEqualTo(1.0);
        LogEvent event = (LogEvent) messages.get(0);
        assertThat(event.getData().get("event")).isEqualTo("offboardingAttempt");
        assertThat(event.getData().get("participantId")).isEqualTo(pid.toString());
        Map<String, Object> fields = (Map<String, Object>) event.getData().get("offboarding");
        assertThat(fields.get("recovered")).isEqualTo(true);
        assertThat(fields.get("result")).isEqualTo("COMPLETED");
        assertThat(event.getFormattedMessage()).contains("ended COMPLETED");
    }

    @Test
    void jobMetricsAndLogEvent() {
        capture(JobMetrics.class);
        JobMetrics metrics = new JobMetrics(registry);
        metrics.run("j");
        metrics.items("j", 3);
        metrics.failure("j", "item-1", "why");
        assertThat(registry.counter("offboarding_job_runs_total", "job", "j").count())
                .isEqualTo(1.0);
        assertThat(registry.counter("offboarding_job_items_total", "job", "j").count())
                .isEqualTo(3.0);
        assertThat(registry.counter("offboarding_job_failures_total", "job", "j")
                        .count())
                .isEqualTo(1.0);
        assertThat(((LogEvent) messages.get(0)).getData().get("item")).isEqualTo("item-1");
        java.util.HashMap<String, Object> withNull = new java.util.HashMap<>();
        withNull.put("a", null);
        withNull.put("b", "x");
        LogEvent event = new LogEvent("m", withNull);
        assertThat(event.getData().get("a")).isNull();
        assertThat(event.getData().get("b")).isEqualTo("x");
        assertThat(event.getFormattedMessage()).isEqualTo("m");
    }

    @Test
    void refusalLog() {
        capture(RefusalLog.class);
        RefusalLog log = new RefusalLog(registry);
        String pid = UUID.randomUUID().toString();
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "none").subject("op-1").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
        log.refused(
                new MockHttpServletRequest("POST", "/v1/participants/" + pid + "/offboardings"),
                ProblemType.INVALID_STATE);
        SecurityContextHolder.clearContext();
        log.refused(new MockHttpServletRequest("GET", "/elsewhere"), ProblemType.RESOURCE_NOT_FOUND);
        assertThat(registry.counter(
                                "offboarding_refused_requests_total",
                                "operation",
                                "offboardParticipant",
                                "status",
                                "409",
                                "reason",
                                "invalidState")
                        .count())
                .isEqualTo(1.0);
        LogEvent first = (LogEvent) messages.get(0);
        assertThat(first.getData().get("participantId")).isEqualTo(pid);
        assertThat(first.getData().get("userId")).isEqualTo("op-1");
        LogEvent second = (LogEvent) messages.get(1);
        assertThat(second.getData().get("participantId")).isNull();
        assertThat(second.getData().get("userId")).isNull();
        assertThat(second.getData().get("operation")).isEqualTo("unknown");
    }

    @org.junit.jupiter.api.Test
    void jobCountersExistBeforeAnyRun() {
        io.micrometer.core.instrument.simple.SimpleMeterRegistry registry =
                new io.micrometer.core.instrument.simple.SimpleMeterRegistry();
        new JobMetrics(registry);
        for (String job : JobMetrics.JOBS) {
            org.assertj.core.api.Assertions.assertThat(registry.find("offboarding_job_runs_total")
                            .tag("job", job)
                            .counter())
                    .isNotNull();
        }
    }
}

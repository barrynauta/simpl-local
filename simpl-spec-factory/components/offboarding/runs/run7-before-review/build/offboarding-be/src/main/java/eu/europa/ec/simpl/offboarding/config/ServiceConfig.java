package eu.europa.ec.simpl.offboarding.config;

import eu.europa.ec.simpl.offboarding.domain.EmailRenderer;
import eu.europa.ec.simpl.offboarding.domain.ExpiryCalculator;
import eu.europa.ec.simpl.offboarding.jobs.Jobs;
import eu.europa.ec.simpl.offboarding.jobs.OutboxRelay;
import eu.europa.ec.simpl.offboarding.observability.AttemptLog;
import eu.europa.ec.simpl.offboarding.observability.JobMetrics;
import eu.europa.ec.simpl.offboarding.observability.RefusalLog;
import eu.europa.ec.simpl.offboarding.service.AttemptRecorder;
import eu.europa.ec.simpl.offboarding.service.ChangeRunner;
import eu.europa.ec.simpl.offboarding.service.CheckRunner;
import eu.europa.ec.simpl.offboarding.service.DomainClock;
import eu.europa.ec.simpl.offboarding.service.ForcedRequestService;
import eu.europa.ec.simpl.offboarding.service.OffboardingService;
import eu.europa.ec.simpl.offboarding.service.ParticipantReader;
import eu.europa.ec.simpl.offboarding.service.Ports;
import eu.europa.ec.simpl.offboarding.service.RecoveryService;
import eu.europa.ec.simpl.offboarding.service.Retrier;
import eu.europa.ec.simpl.offboarding.service.Stores;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;

/** Wires the domain services to their ports (CODE-11). */
@Configuration(proxyBeanMethods = false)
public class ServiceConfig {

    @Bean
    DomainClock domainClock(OffboardingProperties p) {
        return new DomainClock(Clock.systemUTC(), p.testClock());
    }

    @Bean(destroyMethod = "shutdown")
    ExecutorService callExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }

    @Bean
    Retrier retrier(OffboardingProperties p) {
        return new Retrier(p.retryWaits());
    }

    @Bean
    EmailRenderer emailRenderer(OffboardingProperties p) {
        return new EmailRenderer(p.dataSpaceName(), p.authorityName(), p.authorityContact(), ZoneId.of(p.timeZone()));
    }

    @Bean
    ExpiryCalculator expiryCalculator(OffboardingProperties p) {
        return new ExpiryCalculator(
                ZoneId.of(p.timeZone()), p.forcedRequestExpiryWorkingDays(), p.forcedRequestExpiry());
    }

    @Bean
    AttemptLog attemptLog(MeterRegistry registry) {
        return new AttemptLog(registry);
    }

    @Bean
    RefusalLog refusalLog(MeterRegistry registry) {
        return new RefusalLog(registry);
    }

    @Bean
    JobMetrics jobMetrics(MeterRegistry registry) {
        return new JobMetrics(registry);
    }

    @Bean
    AttemptRecorder attemptRecorder(
            Stores.Attempts attempts, DomainClock clock, EmailRenderer renderer, AttemptLog log) {
        return new AttemptRecorder(attempts, clock, renderer, log);
    }

    @Bean
    CheckRunner checkRunner(
            Ports.IdentityProvider idp,
            Ports.Catalogue catalogue,
            Ports.Agents agents,
            Ports.Tokens tokens,
            Retrier retrier,
            ExecutorService callExecutor,
            OffboardingProperties p) {
        return new CheckRunner(
                idp, catalogue, agents, tokens, retrier, callExecutor, p.checksDeadline(), p.maxAgents());
    }

    @Bean
    ChangeRunner changeRunner(
            Ports.IdentityProvider idp,
            Ports.Onboarding onboarding,
            Ports.UsersRoles usersRoles,
            Ports.Tokens tokens,
            Stores.Attempts attempts,
            Retrier retrier,
            AttemptRecorder recorder) {
        return new ChangeRunner(idp, onboarding, usersRoles, tokens, attempts, retrier, recorder);
    }

    @Bean
    OffboardingService offboardingService(
            ParticipantReader reader,
            Stores.Attempts attempts,
            Stores.Locks locks,
            CheckRunner checks,
            ChangeRunner changes,
            AttemptRecorder recorder,
            DomainClock clock,
            OffboardingProperties p) {
        return new OffboardingService(
                reader, attempts, locks, checks, changes, recorder, clock, p.callDeadline(), p.lockTtl());
    }

    @Bean
    @SuppressWarnings("java:S107")
    ForcedRequestService forcedRequestService(
            ParticipantReader reader,
            Stores.Attempts attempts,
            Stores.Locks locks,
            Stores.ForcedRequests requests,
            OffboardingService offboardings,
            CheckRunner checks,
            ChangeRunner changes,
            AttemptRecorder recorder,
            ExpiryCalculator expiry,
            DomainClock clock,
            OffboardingProperties p) {
        return new ForcedRequestService(
                reader,
                attempts,
                locks,
                requests,
                offboardings,
                checks,
                changes,
                recorder,
                expiry,
                clock,
                p.callDeadline());
    }

    @Bean
    RecoveryService recoveryService(
            Stores.Attempts attempts,
            Ports.IdentityProvider idp,
            AttemptRecorder recorder,
            JobMetrics metrics,
            OffboardingProperties p) {
        return new RecoveryService(attempts, idp, recorder, metrics, p.callTimeout());
    }

    @Bean
    OutboxRelay outboxRelay(
            Stores.Outbox outbox, KafkaTemplate<String, String> kafka, JobMetrics metrics, OffboardingProperties p) {
        return new OutboxRelay(outbox, kafka, p.kafkaTopic(), metrics, Duration.ofSeconds(5));
    }

    @Bean
    Jobs jobs(
            Stores.ForcedRequests requests,
            Stores.Retention retention,
            RecoveryService recovery,
            OutboxRelay relay,
            DomainClock clock,
            JobMetrics metrics,
            OffboardingProperties p) {
        return new Jobs(requests, retention, recovery, relay, clock, metrics, p.auditRetention());
    }
}

package eu.simpl.offboarding.service;

import eu.simpl.offboarding.client.AgentClient;
import eu.simpl.offboarding.client.AgentClient.Answer;
import eu.simpl.offboarding.client.AgentClient.Kind;
import eu.simpl.offboarding.client.Http;
import eu.simpl.offboarding.client.Neighbours;
import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.Domain.Check;
import eu.simpl.offboarding.domain.Domain.CheckOutcome;
import eu.simpl.offboarding.domain.Domain.CredentialStatus;
import eu.simpl.offboarding.domain.Domain.Outcome;
import eu.simpl.offboarding.domain.Domain.Participant;
import eu.simpl.offboarding.domain.Domain.ParticipantAgent;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.net.InetAddress;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/**
 * Runs the applicable checks in parallel within the checks deadline (AD-07, AD-08, AD-09, C3 to C7, M6).
 * Transient failures (timeout, connection failure, 502, 503, 504) are retried after the configured waits; anything
 * else is not. Per-agent circuit breaker (C28).
 */
@Component
public class CheckRunner {
    private final AgentClient agents;
    private final Neighbours neighbours;
    private final OffboardingProperties p;
    private final CircuitBreakerRegistry breakers;
    private final ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor();

    public CheckRunner(AgentClient agents, Neighbours neighbours, OffboardingProperties p) {
        this.agents = agents;
        this.neighbours = neighbours;
        this.p = p;
        this.breakers = CircuitBreakerRegistry.of(CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(p.breakerFailures()).minimumNumberOfCalls(p.breakerFailures())
                .failureRateThreshold(100f).waitDurationInOpenState(p.breakerOpen())
                .permittedNumberOfCallsInHalfOpenState(1).build());
    }

    /**
     * @param neverHeldCredential the participant has no agent and no credential in any status (A18), or null when
     *                            that could not be read (then the contract check is NOT_POSSIBLE)
     */
    public List<CheckOutcome> run(Participant participant, Boolean neverHeldCredential, Instant deadline) {
        CompletableFuture<CheckOutcome> contracts = async(() -> contractCheck(participant, neverHeldCredential,
                deadline));
        CompletableFuture<CheckOutcome> catalogue = async(() -> catalogueCheck(participant, neverHeldCredential,
                deadline));
        return List.of(await(contracts, Check.ACTIVE_CONTRACTS, deadline),
                await(catalogue, Check.ACTIVE_RESOURCE_DESCRIPTIONS, deadline));
    }

    CheckOutcome contractCheck(Participant participant, Boolean neverHeld, Instant deadline) {
        List<ParticipantAgent> all = participant.agents() == null ? List.of() : participant.agents();
        if (all.isEmpty()) {
            return CheckOutcome.of(Check.ACTIVE_CONTRACTS,
                    Boolean.TRUE.equals(neverHeld) ? Outcome.NOT_APPLICABLE : Outcome.NOT_POSSIBLE);
        }
        Set<String> trusted = new LinkedHashSet<>();
        all.stream().map(ParticipantAgent::credentialId).filter(Objects::nonNull).forEach(trusted::add);
        Set<String> asked = new LinkedHashSet<>();
        boolean notAsked = false;
        for (ParticipantAgent a : all) {
            if (a.credentialStatus() == CredentialStatus.VALID) {
                asked.add(a.tier2Fqdn());
            } else {
                notAsked = true;
            }
        }
        if (asked.isEmpty()) {
            return CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE);
        }
        List<CompletableFuture<Answer>> calls = new ArrayList<>();
        for (String host : asked.stream().limit(20).toList()) {
            calls.add(async(() -> askAgent(host, trusted, deadline)));
        }
        boolean incomplete = notAsked || asked.size() > 20;
        int total = 0;
        for (CompletableFuture<Answer> f : calls) {
            Answer a = awaitAnswer(f, deadline);
            if (a.kind() != Kind.OK) {
                incomplete = true;
            } else {
                total += a.agreements() + a.negotiations();
            }
        }
        if (incomplete) {
            return CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE);
        }
        return total > 0 ? CheckOutcome.failed(Check.ACTIVE_CONTRACTS, total)
                : CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.PASSED);
    }

    Answer askAgent(String host, Set<String> trusted, Instant deadline) {
        InetAddress address = agents.checkedAddress(host);
        if (address == null) {
            return new Answer(Kind.REFUSED_ADDRESS, 0, 0);
        }
        CircuitBreaker breaker = breakers.circuitBreaker(host);
        return withRetry(() -> {
            if (!breaker.tryAcquirePermission()) {
                return new Answer(Kind.FAILED, 0, 0);
            }
            long start = System.nanoTime();
            Answer a = agents.call(host, address, trusted, callTimeout(deadline).toMillis());
            long took = System.nanoTime() - start;
            if (a.kind() == Kind.OK) {
                breaker.onSuccess(took, TimeUnit.NANOSECONDS);
            } else {
                breaker.onError(took, TimeUnit.NANOSECONDS, new IllegalStateException(a.kind().name()));
            }
            return a;
        }, a -> a.kind() == Kind.TRANSIENT, deadline);
    }

    CheckOutcome catalogueCheck(Participant participant, Boolean neverHeld, Instant deadline) {
        if (!participant.isProvider() || Boolean.TRUE.equals(neverHeld)) {
            return CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_APPLICABLE);
        }
        Http.Resp r = withRetry(() -> neighbours.catalogueSummary(participant.id(), callTimeout(deadline)),
                Http.Resp::transientFailure, deadline);
        Optional<Integer> active = r.status() == 200 ? catalogueCount(r, participant) : Optional.empty();
        if (active.isEmpty()) {
            return CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_POSSIBLE);
        }
        return active.get() > 0 ? CheckOutcome.failed(Check.ACTIVE_RESOURCE_DESCRIPTIONS, active.get())
                : CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.PASSED);
    }

    static Optional<Integer> catalogueCount(Http.Resp r, Participant participant) {
        var b = r.body();
        if (b == null || !b.isObject() || b.size() != 3 || !b.path("active").isInt() || b.path("active").asInt() < 0
                || !b.path("countedAt").isString()
                || !participant.id().toString().equalsIgnoreCase(b.path("participantId").asString(""))) {
            return Optional.empty();
        }
        try {
            java.time.OffsetDateTime.parse(b.path("countedAt").asString());
        } catch (RuntimeException e) {
            return Optional.empty();
        }
        return Optional.of(b.path("active").asInt());
    }

    /** One call and up to the configured retries after the configured waits, never past the deadline. */
    <T> T withRetry(Supplier<T> call, java.util.function.Predicate<T> retryable, Instant deadline) {
        T result = call.get();
        for (Duration wait : p.retryWaits()) {
            if (!retryable.test(result) || Instant.now().plus(wait).isAfter(deadline)) {
                return result;
            }
            try {
                Thread.sleep(wait);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return result;
            }
            result = call.get();
        }
        return result;
    }

    Duration callTimeout(Instant deadline) {
        Duration left = Duration.between(Instant.now(), deadline);
        Duration t = left.compareTo(p.callTimeout()) < 0 ? left : p.callTimeout();
        return t.isNegative() || t.isZero() ? Duration.ofMillis(1) : t;
    }

    private <T> CompletableFuture<T> async(Supplier<T> s) {
        return CompletableFuture.supplyAsync(s, pool);
    }

    private static CheckOutcome await(CompletableFuture<CheckOutcome> f, Check check, Instant deadline) {
        try {
            long ms = Math.max(1, Duration.between(Instant.now(), deadline).toMillis());
            return f.get(ms, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            f.cancel(true);
            return CheckOutcome.of(check, Outcome.NOT_POSSIBLE);
        } catch (Exception e) {
            f.cancel(true);
            return CheckOutcome.of(check, Outcome.NOT_POSSIBLE);
        }
    }

    private static Answer awaitAnswer(CompletableFuture<Answer> f, Instant deadline) {
        try {
            long ms = Math.max(1, Duration.between(Instant.now(), deadline).toMillis());
            return f.get(ms, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new Answer(Kind.FAILED, 0, 0);
        } catch (Exception e) {
            f.cancel(true);
            return new Answer(Kind.FAILED, 0, 0);
        }
    }
}

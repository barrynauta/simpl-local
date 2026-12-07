package eu.simpl.offboarding.api;

import eu.simpl.offboarding.client.CallOutcome;
import eu.simpl.offboarding.client.Http;
import eu.simpl.offboarding.client.Neighbours;
import eu.simpl.offboarding.client.Retrying;
import eu.simpl.offboarding.client.SimplHttpClientAdapter;
import eu.simpl.offboarding.config.AppClock;
import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.ContractCheck;
import eu.simpl.offboarding.domain.Model.Agent;
import eu.simpl.offboarding.domain.Model.Check;
import eu.simpl.offboarding.domain.Model.CheckOutcome;
import eu.simpl.offboarding.domain.Model.Outcome;
import eu.simpl.offboarding.domain.Model.Participant;
import eu.simpl.offboarding.web.Filters;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/** Runs the checks of BP-OB.02 and BP-OB.03 in parallel within the checks deadline (C6, M6). */
@Component
public class Checks {
    private static final List<String> ALL_STATUSES = List.of("VALID", "SUSPENDED", "REVOKED", "EXPIRED");
    private final Neighbours neighbours;
    private final SimplHttpClientAdapter agents;
    private final ExecutorService executor;
    private final OffboardingProperties props;
    private final AppClock clock;

    public Checks(Neighbours neighbours, SimplHttpClientAdapter agents, ExecutorService checkExecutor,
                  OffboardingProperties props, AppClock clock) {
        this.neighbours = neighbours;
        this.agents = agents;
        this.executor = checkExecutor;
        this.props = props;
        this.clock = clock;
    }

    public List<CheckOutcome> run(Participant p, String idpToken, Instant started) {
        Instant deadline = started.plus(props.checksDeadline());
        if (p.agents().isEmpty() && neverHeldCredential(p.id(), idpToken, deadline)) {
            return List.of(CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_APPLICABLE),
                    CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_APPLICABLE));
        }
        ContractCheck.Plan plan = ContractCheck.plan(p.agents(), props.maxAgents());
        Set<String> credentialIds = p.agents().stream().map(Agent::credentialId).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<String, Future<Integer>> calls = new LinkedHashMap<>();
        for (String host : plan.hostsToAsk()) {
            calls.put(host, submit(() -> agents.activeContracts(host, credentialIds, deadline)));
        }
        Future<Integer> catalogue = p.provider() ? submit(() -> catalogue(p.id(), deadline)) : null;
        Map<String, Integer> results = new HashMap<>();
        calls.forEach((host, f) -> results.put(host, await(f, deadline)));
        CheckOutcome contracts = p.agents().isEmpty()
                ? CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE)
                : ContractCheck.evaluate(plan, results);
        CheckOutcome descriptions = catalogue == null
                ? CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_APPLICABLE)
                : ContractCheck.resourceDescriptions(await(catalogue, deadline));
        return List.of(contracts, descriptions);
    }

    /** A18, A40: no agent and no credential in any status, read with the same exchanged token. */
    boolean neverHeldCredential(String participantId, String token, Instant deadline) {
        for (String status : ALL_STATUSES) {
            Duration left = left(deadline);
            try {
                List<String> ids = neighbours.credentialIds(participantId, status, token, left);
                if (ids == null || !ids.isEmpty()) {
                    return false;
                }
            } catch (Http.NoAnswer e) {
                return false;
            }
        }
        return true;
    }

    Integer catalogue(String participantId, Instant deadline) {
        CallOutcome o = Retrying.run(t -> catalogueOnce(participantId, t), props.retryWaitList(),
                props.callTimeout(), deadline, clock);
        return o.kind() == CallOutcome.Kind.OK ? o.count() : null;
    }

    CallOutcome catalogueOnce(String participantId, Duration timeout) {
        try {
            Http.Reply r = neighbours.catalogueSummary(participantId, timeout);
            if (r.status() != 200) {
                return CallOutcome.forStatus(r.status());
            }
            return validSummary(r.body(), participantId) ? CallOutcome.ok(r.body().get("active").asInt())
                    : CallOutcome.finalFailure(false);
        } catch (Http.NoAnswer e) {
            return CallOutcome.transientFailure();
        }
    }

    static boolean validSummary(JsonNode b, String participantId) {
        if (b == null || !b.isObject() || !b.path("active").isIntegralNumber() || b.path("active").asInt() < 0
                || !b.path("countedAt").isString()) {
            return false;
        }
        try {
            OffsetDateTime.parse(b.get("countedAt").asString());
        } catch (RuntimeException e) {
            return false;
        }
        return !b.has("participantId") || participantId.equalsIgnoreCase(b.path("participantId").asString());
    }

    private <T> Future<T> submit(Callable<T> task) {
        Map<String, String> mdc = MDC.getCopyOfContextMap();
        return executor.submit(() -> {
            if (mdc != null) {
                MDC.setContextMap(mdc);
            }
            try {
                return task.call();
            } finally {
                MDC.clear();
            }
        });
    }

    private <T> T await(Future<T> f, Instant deadline) {
        try {
            return f.get(Math.max(1, left(deadline).toMillis()), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            f.cancel(true);
            return null;
        }
    }

    private Duration left(Instant deadline) {
        Duration d = Duration.between(clock.now(), deadline);
        return d.isNegative() ? Duration.ZERO : d;
    }

    static String correlation() {
        return Filters.correlationId();
    }
}

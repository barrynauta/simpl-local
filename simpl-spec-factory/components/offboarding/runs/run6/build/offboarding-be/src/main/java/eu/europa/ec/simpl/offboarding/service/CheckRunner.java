package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.client.AgentChecker;
import eu.europa.ec.simpl.offboarding.client.CallContext;
import eu.europa.ec.simpl.offboarding.client.CallFailure;
import eu.europa.ec.simpl.offboarding.client.Neighbours;
import eu.europa.ec.simpl.offboarding.client.TokenProvider;
import eu.europa.ec.simpl.offboarding.domain.CheckEvaluator;
import eu.europa.ec.simpl.offboarding.domain.CheckEvaluator.AgentCounts;
import eu.europa.ec.simpl.offboarding.domain.Model.Agent;
import eu.europa.ec.simpl.offboarding.domain.Model.Check;
import eu.europa.ec.simpl.offboarding.domain.Model.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.Model.Outcome;
import eu.europa.ec.simpl.offboarding.domain.Model.Participant;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Runs every applicable check in parallel (OFFB-5 to OFFB-8, D152, A22): agents and the Catalogue start together, the
 * checks end at the checks deadline, a check without an answer then is NOT_POSSIBLE.
 */
public class CheckRunner {
    private static final List<String> ALL_STATUSES = List.of("VALID", "SUSPENDED", "REVOKED", "EXPIRED");
    private final Neighbours neighbours;
    private final AgentChecker agents;
    private final TokenProvider tokens;
    private final ExecutorService executor;
    private final int maxAgents;

    public CheckRunner(
            Neighbours neighbours, AgentChecker agents, TokenProvider tokens, ExecutorService executor, int maxAgents) {
        this.neighbours = neighbours;
        this.agents = agents;
        this.tokens = tokens;
        this.executor = executor;
        this.maxAgents = maxAgents;
    }

    public List<CheckOutcome> run(Participant p, CallContext ctx) {
        boolean neverHeld = false;
        boolean listsFailed = false;
        if (p.agents().isEmpty()) {
            try {
                String exchanged = tokens.exchanged(ctx.operator());
                int total = 0;
                for (String status : ALL_STATUSES) {
                    total += neighbours
                            .credentials(p.id(), status, exchanged, ctx)
                            .size();
                }
                neverHeld = total == 0;
            } catch (CallFailure | Neighbours.BadAnswer e) {
                listsFailed = true;
            }
        }
        CompletableFuture<CheckOutcome> contracts;
        if (neverHeld) {
            contracts =
                    CompletableFuture.completedFuture(CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_APPLICABLE));
        } else if (p.agents().isEmpty() || listsFailed) {
            contracts =
                    CompletableFuture.completedFuture(CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE));
        } else {
            contracts = contracts(p, ctx);
        }
        CompletableFuture<CheckOutcome> descriptions;
        if (!p.isProvider() || neverHeld) {
            descriptions = CompletableFuture.completedFuture(
                    CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_APPLICABLE));
        } else {
            descriptions = CompletableFuture.supplyAsync(
                    () -> CheckEvaluator.resourceDescriptions(neighbours.activeResourceDescriptions(p.id(), ctx)),
                    executor);
        }
        return List.of(
                await(contracts, ctx.deadline(), Check.ACTIVE_CONTRACTS),
                await(descriptions, ctx.deadline(), Check.ACTIVE_RESOURCE_DESCRIPTIONS));
    }

    private CompletableFuture<CheckOutcome> contracts(Participant p, CallContext ctx) {
        List<Agent> valid = new ArrayList<>();
        boolean incomplete = false;
        Set<String> ids = new LinkedHashSet<>();
        for (Agent a : p.agents()) {
            if ("VALID".equals(a.credentialStatus())) {
                ids.add(a.credentialId());
                if (valid.size() < maxAgents) {
                    valid.add(a);
                } else {
                    incomplete = true;
                }
            } else {
                incomplete = true;
            }
        }
        List<CompletableFuture<AgentCounts>> calls = new ArrayList<>();
        for (Agent a : valid) {
            calls.add(CompletableFuture.supplyAsync(() -> agents.check(a.tier2Fqdn(), ids, ctx), executor));
        }
        final boolean notAll = incomplete;
        return CompletableFuture.allOf(calls.toArray(CompletableFuture[]::new)).thenApply(v -> {
            List<AgentCounts> answers = new ArrayList<>();
            calls.forEach(c -> answers.add(c.join()));
            return CheckEvaluator.contracts(answers, notAll);
        });
    }

    static CheckOutcome await(CompletableFuture<CheckOutcome> f, Instant deadline, Check check) {
        long left = Math.max(1, Duration.between(Instant.now(), deadline).toMillis());
        try {
            return f.get(left, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            return CheckOutcome.of(check, Outcome.NOT_POSSIBLE);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return CheckOutcome.of(check, Outcome.NOT_POSSIBLE);
        } catch (Exception e) {
            return CheckOutcome.of(check, Outcome.NOT_POSSIBLE);
        }
    }
}

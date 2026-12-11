package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.domain.AgentResult;
import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.ContractCheckEvaluator;
import eu.europa.ec.simpl.offboarding.domain.ContractCheckEvaluator.Plan;
import eu.europa.ec.simpl.offboarding.domain.Enums.CheckType;
import eu.europa.ec.simpl.offboarding.domain.Enums.CredentialStatus;
import eu.europa.ec.simpl.offboarding.domain.Enums.Outcome;
import eu.europa.ec.simpl.offboarding.domain.ParticipantInfo;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

/**
 * Runs both checks in parallel within the checks deadline (OFFB-5 to OFFB-7, D152): every check runs and shows its
 * own outcome; a check without an answer at the deadline is NOT_POSSIBLE.
 */
@Slf4j
public class CheckRunner {
    private final Ports.IdentityProvider identityProvider;
    private final Ports.Catalogue catalogue;
    private final Ports.Agents agents;
    private final Ports.Tokens tokens;
    private final Retrier retrier;
    private final ExecutorService executor;
    private final Duration checksDeadline;
    private final int maxAgents;

    public CheckRunner(
            Ports.IdentityProvider identityProvider,
            Ports.Catalogue catalogue,
            Ports.Agents agents,
            Ports.Tokens tokens,
            Retrier retrier,
            ExecutorService executor,
            Duration checksDeadline,
            int maxAgents) {
        this.identityProvider = identityProvider;
        this.catalogue = catalogue;
        this.agents = agents;
        this.tokens = tokens;
        this.retrier = retrier;
        this.executor = executor;
        this.checksDeadline = checksDeadline;
        this.maxAgents = maxAgents;
    }

    public List<CheckOutcome> run(ParticipantInfo participant, Operator operator, Deadline call) {
        Deadline checks = call.cap(checksDeadline);
        Plan plan = ContractCheckEvaluator.plan(participant.agentsOrEmpty(), maxAgents);
        if (plan.noAgents()) {
            return withoutAgents(participant, operator, checks);
        }
        Set<String> bound = participant.agentsOrEmpty().stream()
                .filter(a -> a.credentialStatus() == CredentialStatus.VALID)
                .map(ParticipantInfo.Agent::credentialId)
                .collect(Collectors.toSet());
        List<CompletableFuture<AgentResult>> calls = new ArrayList<>();
        for (String host : plan.hostsToAsk()) {
            calls.add(submit(() -> agents.activeContracts(host, bound, checks)));
        }
        CompletableFuture<CheckOutcome> resource = participant.isProvider()
                ? submit(() -> resourceCheck(participant, checks))
                : CompletableFuture.completedFuture(notApplicable());
        List<AgentResult> results = new ArrayList<>();
        for (int i = 0; i < calls.size(); i++) {
            results.add(await(
                    calls.get(i),
                    checks,
                    AgentResult.notPossible(plan.hostsToAsk().get(i), "deadline")));
        }
        CheckOutcome contracts = ContractCheckEvaluator.combine(plan, results);
        return List.of(contracts, await(resource, checks, notPossible()));
    }

    private List<CheckOutcome> withoutAgents(ParticipantInfo participant, Operator operator, Deadline checks) {
        Boolean anyCredential;
        try {
            anyCredential = anyCredentialInAnyStatus(participant, operator, checks);
        } catch (RuntimeException e) {
            log.warn("credential lists of participant {} could not be read: {}", participant.id(), e.getMessage());
            anyCredential = null;
        }
        CheckOutcome contracts = anyCredential == null
                ? CheckOutcome.of(CheckType.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE)
                : ContractCheckEvaluator.withoutAgents(anyCredential);
        CheckOutcome resource;
        if (!participant.isProvider() || Boolean.FALSE.equals(anyCredential)) {
            resource = notApplicable();
        } else {
            resource = resourceCheck(participant, checks);
        }
        return List.of(contracts, resource);
    }

    /** Reads the credential lists of every status with one exchanged token (A40, D150). */
    private boolean anyCredentialInAnyStatus(ParticipantInfo participant, Operator operator, Deadline checks) {
        String token = tokens.exchange(operator.token());
        boolean any = false;
        for (CredentialStatus status : CredentialStatus.values()) {
            any |= !retrier.call(
                            () -> identityProvider.listCredentials(participant.id(), status, token, checks), checks)
                    .isEmpty();
        }
        return any;
    }

    CheckOutcome resourceCheck(ParticipantInfo participant, Deadline checks) {
        try {
            int active = retrier.call(() -> catalogue.activeResourceDescriptions(participant.id(), checks), checks);
            return CheckOutcome.counted(CheckType.ACTIVE_RESOURCE_DESCRIPTIONS, active);
        } catch (RuntimeException e) {
            log.warn("resource description check of participant {} not possible: {}", participant.id(), e.getMessage());
            return notPossible();
        }
    }

    private <T> CompletableFuture<T> submit(Supplier<T> task) {
        return CompletableFuture.supplyAsync(ContextPropagation.wrap(task), executor);
    }

    static <T> T await(CompletableFuture<T> future, Deadline deadline, T fallback) {
        try {
            return future.get(deadline.remaining().toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException | ExecutionException e) {
            return fallback;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return fallback;
        }
    }

    private static CheckOutcome notApplicable() {
        return CheckOutcome.of(CheckType.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_APPLICABLE);
    }

    private static CheckOutcome notPossible() {
        return CheckOutcome.of(CheckType.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_POSSIBLE);
    }
}

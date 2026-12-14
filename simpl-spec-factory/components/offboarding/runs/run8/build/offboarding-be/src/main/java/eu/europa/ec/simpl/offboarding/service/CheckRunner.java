package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.client.CatalogueClient;
import eu.europa.ec.simpl.offboarding.client.IdentityProviderClient;
import eu.europa.ec.simpl.offboarding.client.NeighbourUnavailableException;
import eu.europa.ec.simpl.offboarding.client.SimplHttpClientAdapter;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.domain.AgentAnswer;
import eu.europa.ec.simpl.offboarding.domain.CheckEvaluator;
import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.CheckType;
import eu.europa.ec.simpl.offboarding.domain.Deadline;
import eu.europa.ec.simpl.offboarding.domain.Outcome;
import eu.europa.ec.simpl.offboarding.domain.Participant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

/**
 * Runs the checks (OFFB-5 to OFFB-7, D152): every agent whose latest credential is VALID (at most 20, in list order)
 * and the Catalogue, all in parallel, every check to its own outcome, ended at the checks deadline.
 */
@Log4j2
@Component
public class CheckRunner {

    static final List<String> CREDENTIAL_STATUSES = List.of("VALID", "SUSPENDED", "REVOKED", "EXPIRED");

    private final SimplHttpClientAdapter agents;
    private final CatalogueClient catalogue;
    private final IdentityProviderClient identityProvider;
    private final Executor executor;
    private final int maxAgents;

    public CheckRunner(
            SimplHttpClientAdapter agents,
            CatalogueClient catalogue,
            IdentityProviderClient identityProvider,
            @Qualifier("checkExecutor") Executor executor,
            OffboardingProperties properties) {
        this.agents = agents;
        this.catalogue = catalogue;
        this.identityProvider = identityProvider;
        this.executor = executor;
        this.maxAgents = properties.maxAgents();
    }

    public List<CheckOutcome> run(Participant participant, Supplier<String> exchangedToken, Deadline deadline) {
        if (participant.agents().isEmpty()) {
            return runWithoutAgents(participant, exchangedToken, deadline);
        }
        CompletableFuture<CheckOutcome> resources = participant.consumerOnly()
                ? CompletableFuture.completedFuture(CheckEvaluator.resourcesNotApplicable())
                : async(() ->
                        CheckEvaluator.resources(catalogue.activeResourceDescriptions(participant.id(), deadline)));
        CheckOutcome contracts = contracts(participant, deadline);
        CheckOutcome resourceOutcome = await(
                resources, deadline, CheckOutcome.of(CheckType.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_POSSIBLE));
        return List.of(contracts, resourceOutcome);
    }

    private CheckOutcome contracts(Participant participant, Deadline deadline) {
        Map<String, Participant.Agent> valid = new LinkedHashMap<>();
        boolean notAsked = false;
        for (Participant.Agent agent : participant.agents()) {
            if (agent.valid()) {
                valid.putIfAbsent(agent.tier2Fqdn(), agent);
            } else {
                notAsked = true;
                log.info("Agent {} not asked: latest credential {}", agent.tier2Fqdn(), agent.credentialStatus());
            }
        }
        List<Participant.Agent> asked = new ArrayList<>(valid.values());
        if (asked.size() > maxAgents) {
            log.info("{} agents with a VALID credential; only the first {} are asked", asked.size(), maxAgents);
            asked = asked.subList(0, maxAgents);
            notAsked = true;
        }
        Set<String> trusted = participant.agents().stream()
                .filter(Participant.Agent::valid)
                .map(Participant.Agent::credentialId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        List<CompletableFuture<AgentAnswer>> calls = asked.stream()
                .map(agent -> async(() -> agents.activeContracts(agent.tier2Fqdn(), trusted, deadline)))
                .toList();
        List<AgentAnswer> answers = calls.stream()
                .map(f -> await(f, deadline, AgentAnswer.notPossible()))
                .toList();
        return CheckEvaluator.contracts(answers, notAsked);
    }

    /** No recorded agent: NOT_APPLICABLE only when every credential list is empty (A18, A40, F6). */
    private List<CheckOutcome> runWithoutAgents(
            Participant participant, Supplier<String> exchangedToken, Deadline deadline) {
        Boolean anyCredential = anyCredential(participant, exchangedToken, deadline);
        CheckOutcome contracts =
                CheckEvaluator.contractsWithoutAgents(anyCredential != null, Boolean.TRUE.equals(anyCredential));
        CheckOutcome resources;
        if (participant.consumerOnly() || Boolean.FALSE.equals(anyCredential)) {
            resources = CheckEvaluator.resourcesNotApplicable();
        } else {
            resources = CheckEvaluator.resources(catalogue.activeResourceDescriptions(participant.id(), deadline));
        }
        return List.of(contracts, resources);
    }

    private Boolean anyCredential(Participant participant, Supplier<String> exchangedToken, Deadline deadline) {
        try {
            String token = exchangedToken.get();
            for (String status : CREDENTIAL_STATUSES) {
                if (identityProvider.anyCredential(participant.id(), status, token, deadline)) {
                    return true;
                }
            }
            return false;
        } catch (NeighbourUnavailableException e) {
            log.warn("Credential lists of {} could not be read: {}", participant.id(), e.getMessage());
            return null;
        }
    }

    private <T> CompletableFuture<T> async(Supplier<T> work) {
        return CompletableFuture.supplyAsync(work, executor);
    }

    static <T> T await(CompletableFuture<T> future, Deadline deadline, T fallback) {
        try {
            return future.get(Math.max(1, deadline.remaining().toMillis()), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            log.warn("A check had no answer at the checks deadline");
            return fallback;
        } catch (ExecutionException e) {
            log.warn(
                    "A check failed: {}",
                    e.getCause() == null ? e.getMessage() : e.getCause().toString());
            return fallback;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return fallback;
        }
    }
}

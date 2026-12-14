package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.client.AgentClient;
import eu.europa.ec.simpl.offboarding.client.CatalogueClient;
import eu.europa.ec.simpl.offboarding.client.IdentityProviderClient;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ActiveContractSummary;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ActiveResourceDescriptionSummary;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ParticipantRecord;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.domain.Check;
import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.CheckResult;
import eu.europa.ec.simpl.offboarding.exception.NeighbourCallException;
import eu.europa.ec.simpl.offboarding.observability.RequestContext;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Runs the two off-boarding checks (OB-R02, OB-R03) with their deadline (C6, M6). */
@Service
public class CheckService {

    private static final Logger log = LoggerFactory.getLogger(CheckService.class);
    private static final int PAGE_SIZE = 100;

    private final AgentClient agentClient;
    private final CatalogueClient catalogueClient;
    private final IdentityProviderClient idp;
    private final OffboardingProperties props;
    private final ExecutorService executor;
    private final RequestContext ctx;

    public CheckService(
            AgentClient agentClient,
            CatalogueClient catalogueClient,
            IdentityProviderClient idp,
            OffboardingProperties props,
            ExecutorService executor,
            RequestContext ctx) {
        this.agentClient = agentClient;
        this.catalogueClient = catalogueClient;
        this.idp = idp;
        this.props = props;
        this.executor = executor;
        this.ctx = ctx;
    }

    /** Submits a check call, carrying the current request's context onto the executor thread. */
    private <T> Future<T> submitContextual(Callable<T> task) {
        RequestContext.Snapshot snapshot = ctx.capture();
        return executor.submit(() -> {
            ctx.restore(snapshot);
            try {
                return task.call();
            } finally {
                ctx.clear();
            }
        });
    }

    /**
     * True when the participant holds a credential in any status. When no agent is recorded the
     * credential list is read for every status (A40, OFFB-5).
     */
    public boolean holdsCredential(ParticipantRecord participant) {
        if (participant.agents() != null && !participant.agents().isEmpty()) {
            return true;
        }
        for (String status : List.of("VALID", "SUSPENDED", "REVOKED", "EXPIRED")) {
            try {
                if (!idp.listCredentials(participant.id(), status, 0, PAGE_SIZE).isEmpty()) {
                    return true;
                }
            } catch (NeighbourCallException e) {
                log.info("Credential list read for status {} failed; assuming a credential is held", status);
                return true;
            }
        }
        return false;
    }

    public CheckResult runContractCheck(ParticipantRecord participant, boolean holdsCredential, Instant deadline) {
        if (!holdsCredential) {
            return new CheckResult(Check.ACTIVE_CONTRACTS, CheckOutcome.NOT_APPLICABLE, null);
        }
        List<NeighbourModels.AgentRecord> agents = participant.agents() == null ? List.of() : participant.agents();
        List<NeighbourModels.AgentRecord> validAgents = agents.stream()
                .filter(a -> "VALID".equals(a.credentialStatus()))
                .toList();
        boolean anyNotAsked = validAgents.size() < agents.size();
        if (validAgents.isEmpty()) {
            return new CheckResult(Check.ACTIVE_CONTRACTS, CheckOutcome.NOT_POSSIBLE, null);
        }
        Set<String> validIds = validAgents.stream()
                .map(NeighbourModels.AgentRecord::credentialId)
                .collect(Collectors.toSet());
        int asked = Math.min(validAgents.size(), props.getMaxAgentsPerAttempt());
        boolean tooMany = validAgents.size() > props.getMaxAgentsPerAttempt();

        List<Future<Optional<ActiveContractSummary>>> futures = new ArrayList<>();
        for (int i = 0; i < asked; i++) {
            final String host = validAgents.get(i).tier2Fqdn();
            futures.add(
                    submitContextual(() -> Optional.ofNullable(agentClient.getActiveContractSummary(host, validIds))));
        }

        int activeCount = 0;
        boolean failed = false;
        boolean notPossible = tooMany || anyNotAsked;
        for (Future<Optional<ActiveContractSummary>> future : futures) {
            Optional<ActiveContractSummary> answer = await(future, deadline);
            if (answer.isEmpty()) {
                notPossible = true;
                continue;
            }
            ActiveContractSummary summary = answer.get();
            int total = summary.agreements() + summary.negotiations();
            if (total > 0) {
                failed = true;
                activeCount += total;
            }
        }
        if (notPossible) {
            return new CheckResult(Check.ACTIVE_CONTRACTS, CheckOutcome.NOT_POSSIBLE, null);
        }
        if (failed) {
            return new CheckResult(Check.ACTIVE_CONTRACTS, CheckOutcome.FAILED, activeCount);
        }
        return new CheckResult(Check.ACTIVE_CONTRACTS, CheckOutcome.PASSED, null);
    }

    /**
     * Runs both checks together (D152, OFFB-7/AC10): the credential-holding read first, then the
     * contract check and the Catalogue read in parallel. Returns the two outcomes in contract,
     * resource order.
     */
    public List<CheckResult> runAll(ParticipantRecord participant, Instant deadline) {
        boolean holdsCredential = holdsCredential(participant);
        Future<CheckResult> contract = submitContextual(() -> runContractCheck(participant, holdsCredential, deadline));
        Future<CheckResult> resource =
                submitContextual(() -> runResourceDescriptionCheck(participant, holdsCredential));
        return List.of(
                awaitValue(contract, deadline)
                        .orElseGet(() -> new CheckResult(Check.ACTIVE_CONTRACTS, CheckOutcome.NOT_POSSIBLE, null)),
                awaitValue(resource, deadline)
                        .orElseGet(() ->
                                new CheckResult(Check.ACTIVE_RESOURCE_DESCRIPTIONS, CheckOutcome.NOT_POSSIBLE, null)));
    }

    public CheckResult runResourceDescriptionCheck(ParticipantRecord participant, boolean holdsCredential) {
        if (isConsumerOnly(participant) || !holdsCredential) {
            return new CheckResult(Check.ACTIVE_RESOURCE_DESCRIPTIONS, CheckOutcome.NOT_APPLICABLE, null);
        }
        try {
            ActiveResourceDescriptionSummary summary =
                    catalogueClient.getActiveResourceDescriptionSummary(participant.id());
            if (summary.active() == 0) {
                return new CheckResult(Check.ACTIVE_RESOURCE_DESCRIPTIONS, CheckOutcome.PASSED, null);
            }
            return new CheckResult(Check.ACTIVE_RESOURCE_DESCRIPTIONS, CheckOutcome.FAILED, summary.active());
        } catch (NeighbourCallException e) {
            return new CheckResult(Check.ACTIVE_RESOURCE_DESCRIPTIONS, CheckOutcome.NOT_POSSIBLE, null);
        }
    }

    private Optional<ActiveContractSummary> await(Future<Optional<ActiveContractSummary>> future, Instant deadline) {
        long millis = Math.max(1, Duration.between(Instant.now(), deadline).toMillis());
        try {
            return future.get(millis, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            return Optional.empty();
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private <T> Optional<T> awaitValue(Future<T> future, Instant deadline) {
        long millis = Math.max(1, Duration.between(Instant.now(), deadline).toMillis());
        try {
            return Optional.ofNullable(future.get(millis, TimeUnit.MILLISECONDS));
        } catch (TimeoutException e) {
            future.cancel(true);
            return Optional.empty();
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private static boolean isConsumerOnly(ParticipantRecord participant) {
        return participant.participantRoles() != null
                && participant.participantRoles().size() == 1
                && "CONSUMER".equals(participant.participantRoles().get(0));
    }
}

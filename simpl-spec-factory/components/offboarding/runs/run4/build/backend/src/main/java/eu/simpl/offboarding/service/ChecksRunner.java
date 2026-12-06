package eu.simpl.offboarding.service;

import eu.simpl.offboarding.clients.AgentClient;
import eu.simpl.offboarding.clients.CatalogueClient;
import eu.simpl.offboarding.clients.Deadline;
import eu.simpl.offboarding.clients.IdpClient;
import eu.simpl.offboarding.clients.TokenService;
import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.CheckOutcome;
import eu.simpl.offboarding.domain.CheckRules;
import eu.simpl.offboarding.domain.CheckRules.AgentAnswer;
import eu.simpl.offboarding.domain.CheckRules.AgentSelection;
import eu.simpl.offboarding.domain.CheckRules.NotPossible;
import eu.simpl.offboarding.domain.Participant;
import eu.simpl.offboarding.domain.Types.Check;
import eu.simpl.offboarding.domain.Types.CredentialStatus;
import eu.simpl.offboarding.domain.Types.Outcome;
import eu.simpl.offboarding.observability.CallContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

/**
 * Runs the two checks (OFFB-5 to OFFB-8): every asked agent and the Catalogue in parallel, all ending at the
 * checks deadline (30 s after the call started, C6); a target without an answer by then is NOT_POSSIBLE.
 */
@Component
public class ChecksRunner {

    private final AgentClient agents;
    private final CatalogueClient catalogue;
    private final IdpClient idp;
    private final TokenService tokens;
    private final ExecutorService executor;
    private final int maxAgents;

    public ChecksRunner(AgentClient agents, CatalogueClient catalogue, IdpClient idp, TokenService tokens,
                        @Qualifier("checksExecutor") ExecutorService executor, OffboardingProperties props) {
        this.agents = agents;
        this.catalogue = catalogue;
        this.idp = idp;
        this.tokens = tokens;
        this.executor = executor;
        this.maxAgents = props.maxAgents();
    }

    public List<CheckOutcome> run(Plan plan) {
        Participant p = plan.participant();
        Deadline deadline = plan.checksDeadline();
        boolean noAgents = p.agents().isEmpty();
        boolean neverHeld = noAgents && neverHeldCredential(plan);
        AgentSelection selection = CheckRules.selectAgents(p.agents(), maxAgents);
        Set<String> trusted = CheckRules.trustedCredentialIds(p.agents());
        List<Future<AgentAnswer>> asked = new ArrayList<>();
        for (String host : selection.toAsk()) {
            asked.add(submit(() -> agents.ask(host, trusted, deadline)));
        }
        Future<CheckOutcome> resourceFuture = null;
        CheckOutcome resource;
        if (!p.isProvider() || neverHeld) {
            resource = CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_APPLICABLE);
        } else {
            resource = null;
            resourceFuture = submit(() -> catalogue.check(p.id(), deadline));
        }
        List<AgentAnswer> answers = new ArrayList<>();
        for (Future<AgentAnswer> future : asked) {
            answers.add(await(future, deadline, new NotPossible("no answer before the checks deadline")));
        }
        CheckOutcome contract = noAgents ? CheckRules.contractOutcomeWithoutAgents(neverHeld)
                : CheckRules.contractOutcome(answers, selection.incomplete());
        if (resourceFuture != null) {
            resource = await(resourceFuture, deadline, CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_POSSIBLE));
        }
        return List.of(contract, resource);
    }

    /** True only when every credential list (all four statuses) is empty, read with the exchanged token (A18, A40). */
    boolean neverHeldCredential(Plan plan) {
        Optional<String> token = tokens.exchange(plan.operator().token(), plan.checksDeadline());
        if (token.isEmpty()) {
            return false;
        }
        for (CredentialStatus status : List.of(CredentialStatus.VALID, CredentialStatus.SUSPENDED, CredentialStatus.REVOKED, CredentialStatus.EXPIRED)) {
            var list = idp.listCredentials(plan.participantId(), status, token.get(), plan.checksDeadline());
            if (list.isEmpty() || !list.get().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private <T> Future<T> submit(Callable<T> task) {
        CallContext.Snapshot context = CallContext.snapshot();
        try {
            return executor.submit(() -> {
                context.apply();
                try {
                    return task.call();
                } finally {
                    CallContext.clear();
                }
            });
        } catch (RejectedExecutionException e) {
            return java.util.concurrent.CompletableFuture.failedFuture(e);
        }
    }

    static <T> T await(Future<T> future, Deadline deadline, T fallback) {
        try {
            return future.get(Math.max(1, deadline.remaining().toMillis()), TimeUnit.MILLISECONDS);
        } catch (ExecutionException e) {
            org.slf4j.LoggerFactory.getLogger(ChecksRunner.class).warn("A check ended with an error: {}", String.valueOf(e.getCause()), e.getCause());
            return fallback;
        } catch (TimeoutException e) {
            future.cancel(true);
            return fallback;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            future.cancel(true);
            return fallback;
        }
    }
}

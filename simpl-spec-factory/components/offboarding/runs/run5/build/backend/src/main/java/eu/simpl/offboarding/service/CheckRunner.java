package eu.simpl.offboarding.service;

import eu.simpl.offboarding.clients.AgentClient;
import eu.simpl.offboarding.clients.GovernanceNeighbours;
import eu.simpl.offboarding.clients.IdentityProviderClient;
import eu.simpl.offboarding.clients.Participant;
import eu.simpl.offboarding.clients.Participant.Agent;
import eu.simpl.offboarding.domain.AgentAnswer;
import eu.simpl.offboarding.domain.CheckOutcome;
import eu.simpl.offboarding.domain.CheckRules;
import eu.simpl.offboarding.domain.Enums.Check;
import eu.simpl.offboarding.domain.Enums.CredentialStatus;
import eu.simpl.offboarding.domain.Enums.Outcome;
import eu.simpl.offboarding.support.Ctx;
import eu.simpl.offboarding.support.Settings;
import jakarta.annotation.PreDestroy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/**
 * Runs every applicable check in parallel (C6, D152): the agents' contract check and the Catalogue count,
 * ending at the checks deadline (M6); an unanswered check is NOT_POSSIBLE.
 */
@Component
public class CheckRunner {
  private final AgentClient agents;
  private final GovernanceNeighbours neighbours;
  private final IdentityProviderClient idp;
  private final Settings settings;
  private final ExecutorService pool = Executors.newFixedThreadPool(64);

  public CheckRunner(AgentClient agents, GovernanceNeighbours neighbours, IdentityProviderClient idp,
      Settings settings) {
    this.agents = agents;
    this.neighbours = neighbours;
    this.idp = idp;
    this.settings = settings;
  }

  @PreDestroy
  void stop() {
    pool.shutdownNow();
  }

  /** Supplies the exchanged operator token once per attempt (D150). */
  public interface TokenSupplier extends Supplier<String> {}

  public List<CheckOutcome> run(Participant p, TokenSupplier exchanged, Ctx ctx, Instant checksDeadline) {
    List<Agent> all = p.agents();
    List<Future<AgentAnswer>> asked = new ArrayList<>();
    boolean notAsked = false;
    Set<String> validIds = new LinkedHashSet<>();
    for (Agent a : all) {
      if (a.credentialStatus() == CredentialStatus.VALID && a.credentialId() != null) {
        validIds.add(a.credentialId());
      }
    }
    for (Agent a : all) {
      if (a.credentialStatus() != CredentialStatus.VALID || asked.size() >= settings.maxAgents) {
        notAsked = true;
        continue;
      }
      asked.add(pool.submit(() -> agents.activeContracts(a.tier2Fqdn(), validIds, ctx, checksDeadline)));
    }
    Future<Integer> catalogue = null;
    Boolean holdsCredential = null;
    if (all.isEmpty()) {
      holdsCredential = holdsAnyCredential(p, exchanged, ctx, checksDeadline);
    }
    boolean neverHeld = all.isEmpty() && Boolean.FALSE.equals(holdsCredential);
    if (p.provider() && !neverHeld) {
      catalogue = pool.submit(() -> neighbours.activeResourceDescriptions(p.id(), ctx, checksDeadline));
    }
    CheckOutcome contracts = all.isEmpty() ? CheckRules.contractsWithoutAgents(holdsCredential)
        : CheckRules.contracts(collect(asked, checksDeadline), notAsked);
    CheckOutcome rds = catalogue == null ? CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_APPLICABLE)
        : CheckRules.resourceDescriptions(await(catalogue, checksDeadline));
    return List.of(contracts, rds);
  }

  /** A40: no credential in any status, read with the same exchanged token; null when unknown. */
  private Boolean holdsAnyCredential(Participant p, TokenSupplier exchanged, Ctx ctx, Instant deadline) {
    try {
      String token = exchanged.get();
      for (CredentialStatus s : CredentialStatus.values()) {
        if (!idp.listCredentials(p.id(), s, token, ctx, deadline).isEmpty()) {
          return true;
        }
      }
      return false;
    } catch (RuntimeException e) {
      return null;
    }
  }

  private static List<AgentAnswer> collect(List<Future<AgentAnswer>> futures, Instant deadline) {
    List<AgentAnswer> out = new ArrayList<>();
    for (Future<AgentAnswer> f : futures) {
      AgentAnswer a = await(f, deadline);
      out.add(a == null ? AgentAnswer.notPossible() : a);
    }
    return out;
  }

  static <T> T await(Future<T> f, Instant deadline) {
    long ms = Math.max(1, deadline.toEpochMilli() - System.currentTimeMillis());
    try {
      return f.get(ms, TimeUnit.MILLISECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      f.cancel(true);
      return null;
    } catch (Exception e) {
      f.cancel(true);
      return null;
    }
  }
}

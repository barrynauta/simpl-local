package eu.simpl.offboarding.service;

import eu.simpl.offboarding.clients.DeadlineExceeded;
import eu.simpl.offboarding.clients.GovernanceNeighbours;
import eu.simpl.offboarding.clients.GovernanceNeighbours.AccountOutcome;
import eu.simpl.offboarding.clients.IdentityProviderClient;
import eu.simpl.offboarding.clients.IdentityProviderClient.Credential;
import eu.simpl.offboarding.clients.Participant;
import eu.simpl.offboarding.clients.ServiceTokens;
import eu.simpl.offboarding.clients.Unavailable;
import eu.simpl.offboarding.domain.CheckOutcome;
import eu.simpl.offboarding.domain.CheckRules;
import eu.simpl.offboarding.domain.EmailRenderer;
import eu.simpl.offboarding.domain.Enums.CredentialStatus;
import eu.simpl.offboarding.domain.Enums.ParticipantStatus;
import eu.simpl.offboarding.store.AttemptRow;
import eu.simpl.offboarding.store.Store;
import eu.simpl.offboarding.store.StoreUnavailable;
import eu.simpl.offboarding.support.Caller;
import eu.simpl.offboarding.support.Ctx;
import eu.simpl.offboarding.support.DomainClock;
import eu.simpl.offboarding.support.Json;
import eu.simpl.offboarding.support.Settings;
import eu.simpl.offboarding.web.ApiException;
import eu.simpl.offboarding.web.ProblemType;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.node.ObjectNode;

/**
 * The off-boarding flow (AD-03, AD-04, AD-23, AD-24, decision 8): participant read, lock, checks, start entry,
 * Offboarding mark, suspension, revocation, Tier 1 accounts, Offboarded, end entry with the e-mail released.
 */
@Service
public class OffboardingService {
  private static final Logger LOG = LoggerFactory.getLogger(OffboardingService.class);
  public static final String ANOTHER = "ANOTHER_ATTEMPT_COMPLETED";

  /** The answer of a call that recorded an attempt. */
  public record Answer(ObjectNode body, String location) {}

  /** Raised when the lock must stay until it expires (A38 case a). */
  static final class KeepLock extends RuntimeException {
    final ApiException api;

    KeepLock(ApiException api) {
      super(api.getMessage(), null, false, false);
      this.api = api;
    }
  }

  /** The state of one running attempt. */
  final class Run {
    final Caller caller;
    final Participant p;
    final UUID pid;
    final Ctx ctx;
    final UUID attemptId = UUID.randomUUID();
    final UUID owner = UUID.randomUUID();
    final Instant requestedAt;
    final Instant checksDeadline;
    final Instant callDeadline;
    final String reason;
    ObjectNode forced;
    Runnable forcedTx;
    String exchanged;
    int revoked;
    int failedRevocations;
    final List<String> disabled = new ArrayList<>();
    int failedAccounts;

    Run(Caller caller, Participant p, UUID pid, Ctx ctx, String reason) {
      this.caller = caller;
      this.p = p;
      this.pid = pid;
      this.ctx = ctx;
      this.reason = reason;
      this.requestedAt = clock.now();
      this.checksDeadline = ctx.started().plus(settings.checksDeadline);
      this.callDeadline = ctx.started().plus(settings.callDeadline).minusMillis(1500);
    }

    String exchanged() {
      if (exchanged == null) {
        exchanged = tokens.exchange(caller.token());
      }
      return exchanged;
    }
  }

  private final IdentityProviderClient idp;
  private final GovernanceNeighbours neighbours;
  private final ServiceTokens tokens;
  private final CheckRunner checks;
  private final Store store;
  private final DomainClock clock;
  private final Settings settings;
  private final EmailRenderer renderer;
  private final Audit audit;

  public OffboardingService(IdentityProviderClient idp, GovernanceNeighbours neighbours, ServiceTokens tokens,
      CheckRunner checks, Store store, DomainClock clock, Settings settings, EmailRenderer renderer, Audit audit) {
    this.idp = idp;
    this.neighbours = neighbours;
    this.tokens = tokens;
    this.checks = checks;
    this.store = store;
    this.clock = clock;
    this.settings = settings;
    this.renderer = renderer;
    this.audit = audit;
  }

  /** Reads P before anything else (D5 order): 404 when unknown, 503 when it cannot be read. */
  public Participant readParticipant(UUID pid, Ctx ctx) {
    try {
      Participant p = idp.getParticipant(pid.toString(), ctx, ctx.started().plus(settings.callDeadline));
      if (p == null) {
        throw new ApiException(ProblemType.RESOURCE_NOT_FOUND, "The participant does not exist");
      }
      return p;
    } catch (Unavailable e) {
      throw new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE, "The Identity Provider is unavailable");
    }
  }

  /** offboardParticipant. */
  public Answer offboard(Caller caller, UUID pid, String reason, Ctx ctx) {
    Participant p = readParticipant(pid, ctx);
    if (p.status() == ParticipantStatus.OFFBOARDED) {
      throw new ApiException(ProblemType.INVALID_STATE, "The participant is already offboarded");
    }
    if (p.authority()) {
      throw new ApiException(ProblemType.INVALID_STATE, "The governance authority cannot be offboarded");
    }
    Run run = new Run(caller, p, pid, ctx, reason);
    return locked(run, () -> {
      boolean repeat = p.status() == ParticipantStatus.OFFBOARDING && store.hasProof(pid);
      if (repeat) {
        return change(run, List.of());
      }
      List<CheckOutcome> outcomes = checks.run(p, run::exchanged, ctx, run.checksDeadline);
      return CheckRules.allPassed(outcomes) ? change(run, outcomes) : stopped(run, outcomes);
    });
  }

  /** confirmForcedOffboardingRequest after the request checks of ForcedRequests. */
  Answer confirmed(Run run, Store.Forced f) {
    return locked(run, () -> {
      List<CheckOutcome> outcomes = checks.run(run.p, run::exchanged, run.ctx, run.checksDeadline);
      run.forcedTx = () -> {
        if (!store.transition(f.id(), "CONFIRMED", run.caller.subject(), run.attemptId, clock.now())) {
          throw new ApiException(ProblemType.INVALID_STATE, "The request is not pending");
        }
      };
      if (CheckRules.anyFailed(outcomes)) {
        return stopped(run, outcomes);
      }
      ObjectNode summary = Json.object();
      summary.put("id", f.id().toString());
      summary.put("requestedBy", f.requestedBy());
      summary.put("confirmedBy", run.caller.subject());
      summary.put("reason", f.reason());
      run.forced = summary;
      return change(run, outcomes);
    });
  }

  Run newRun(Caller caller, Participant p, UUID pid, Ctx ctx, String reason) {
    return new Run(caller, p, pid, ctx, reason);
  }

  private Answer locked(Run run, java.util.function.Supplier<Answer> body) {
    if (!store.tryLock(run.pid, run.owner, settings.lockTtl)) {
      throw new ApiException(ProblemType.RESOURCE_IN_USE, "An off-boarding of this participant is already running");
    }
    boolean keep = false;
    try {
      return body.get();
    } catch (KeepLock k) {
      keep = true;
      throw k.api;
    } catch (StoreUnavailable e) {
      throw new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE, "The store of the Offboarding service is unavailable");
    } finally {
      if (!keep) {
        store.unlock(run.pid, run.owner);
      }
    }
  }

  private Store.Start start(Run run, List<CheckOutcome> outcomes) {
    return new Store.Start(run.attemptId, run.pid, run.caller.subject(), run.requestedAt, run.reason,
        Json.write(AttemptJson.checks(outcomes)), run.forced == null ? null : Json.write(run.forced), run.owner,
        run.ctx.correlationId());
  }

  private Answer stopped(Run run, List<CheckOutcome> outcomes) {
    Store.End end = new Store.End(run.attemptId, run.pid, clock.now(), "STOPPED", run.p.status().name(), 0, 0,
        List.of(), 0, false, null);
    store.writeStopped(start(run, outcomes), end, run.forcedTx);
    return answer(run, outcomes, end, null);
  }

  private Answer change(Run run, List<CheckOutcome> outcomes) {
    Store.Held held = run.p.hasAddress()
        ? new Store.Held(run.p.applicantEmail(), EmailRenderer.clean(run.p.organization()), run.ctx.traceparent())
        : null;
    store.writeStart(start(run, outcomes), held, UUID.randomUUID(), run.forcedTx);
    try {
      mark(run);
    } catch (KeepLock | ApiException e) {
      throw e;
    } catch (RuntimeException e) {
      LOG.error("unexpected error before the Offboarding mark", e);
      voidStart(run);
      throw new ApiException(ProblemType.INTERNAL_ERROR, "An unexpected error occurred");
    }
    boolean ok;
    try {
      ok = revokeAll(run) && disableAccounts(run) && markOffboarded(run);
    } catch (RuntimeException e) {
      LOG.warn("attempt {} interrupted: {}", run.attemptId, e.getMessage());
      ok = false;
    }
    return finish(run, outcomes, ok, held != null);
  }

  private void voidStart(Run run) {
    Runnable reopen = run.forced == null ? null : () -> store.reopen(UUID.fromString(run.forced.get("id").asString()));
    try {
      store.writeVoid(run.attemptId, run.pid, clock.now(), reopen);
    } catch (StoreUnavailable e) {
      LOG.warn("void entry of {} not written; the recovery job closes it", run.attemptId);
    }
  }

  /** The Offboarding mark with the read-back of M5 (C8, A38). */
  private void mark(Run run) {
    if (run.p.status() != ParticipantStatus.ACTIVE) {
      return;
    }
    if (idp.setStatus(run.pid.toString(), ParticipantStatus.OFFBOARDING, run.ctx, run.callDeadline)) {
      return;
    }
    ParticipantStatus back;
    try {
      back = idp.readStatus(run.pid.toString(), run.ctx, run.callDeadline);
    } catch (Unavailable e) {
      throw new KeepLock(new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE,
          "The Identity Provider is unavailable; the status of the participant is not known"));
    }
    if (back == ParticipantStatus.ACTIVE) {
      voidStart(run);
      throw new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE, "The Identity Provider is unavailable");
    }
  }

  /** AD-23, D130, D149, A25, D136: suspend every VALID one, then revoke every VALID or SUSPENDED one. */
  private boolean revokeAll(Run run) {
    String pid = run.pid.toString();
    String token = run.exchanged();
    List<Credential> valid = idp.listCredentials(pid, CredentialStatus.VALID, token, run.ctx, run.callDeadline);
    String suspendReason = "Off-boarding attempt " + run.attemptId + ": suspended after the Offboarding mark";
    for (Credential c : valid) {
      idp.changeCredential(c.credentialId(), CredentialStatus.SUSPENDED, suspendReason, token, run.ctx,
          run.callDeadline);
    }
    List<Credential> suspended = idp.listCredentials(pid, CredentialStatus.SUSPENDED, token, run.ctx,
        run.callDeadline);
    Map<String, Credential> toRevoke = new LinkedHashMap<>();
    valid.forEach(c -> toRevoke.putIfAbsent(c.credentialId(), c));
    suspended.forEach(c -> toRevoke.putIfAbsent(c.credentialId(), c));
    String revokeReason = "Off-boarding attempt " + run.attemptId + ": revoked";
    for (String id : toRevoke.keySet()) {
      revokeOne(run, id, token, revokeReason);
    }
    return run.failedRevocations == 0;
  }

  private void revokeOne(Run run, String id, String token, String reason) {
    CredentialStatus now;
    try {
      now = idp.credentialStatus(id, token, run.ctx, run.callDeadline);
    } catch (DeadlineExceeded e) {
      run.failedRevocations++;
      throw e;
    } catch (Unavailable e) {
      run.failedRevocations++;
      return;
    }
    if (now == CredentialStatus.REVOKED || now == CredentialStatus.EXPIRED) {
      return;
    }
    if (idp.changeCredential(id, CredentialStatus.REVOKED, reason, token, run.ctx, run.callDeadline)) {
      run.revoked++;
    } else {
      run.failedRevocations++;
    }
  }

  /** AD-21, decision 1 and 2, M1, A27. */
  private boolean disableAccounts(Run run) {
    List<String> ids;
    try {
      ids = neighbours.tier1Users(run.pid.toString(), run.ctx, run.callDeadline);
    } catch (Unavailable e) {
      LOG.warn("recorded Tier 1 accounts of {} could not be read", run.pid);
      return false;
    }
    for (String id : ids) {
      AccountOutcome o = neighbours.disable(id, run.caller.subject(), run.ctx, run.callDeadline);
      if (o == AccountOutcome.DISABLED) {
        run.disabled.add(id);
      } else if (o == AccountOutcome.FAILED) {
        run.failedAccounts++;
      }
    }
    return run.failedAccounts == 0;
  }

  private boolean markOffboarded(Run run) {
    if (idp.setStatus(run.pid.toString(), ParticipantStatus.OFFBOARDED, run.ctx, run.callDeadline)) {
      return true;
    }
    try {
      return idp.readStatus(run.pid.toString(), run.ctx, run.callDeadline) == ParticipantStatus.OFFBOARDED;
    } catch (Unavailable e) {
      return false;
    }
  }

  private Answer finish(Run run, List<CheckOutcome> outcomes, boolean ok, boolean held) {
    String result = ok ? (run.forced != null ? "FORCED" : "COMPLETED") : "INTERRUPTED";
    Instant finishedAt = clock.now();
    Store.End end = new Store.End(run.attemptId, run.pid, finishedAt, result,
        ok ? "OFFBOARDED" : "OFFBOARDING", run.revoked, run.failedRevocations, List.copyOf(run.disabled),
        run.failedAccounts, false, null);
    String subject = null;
    String body = null;
    if (ok && held) {
      EmailRenderer.Email mail = renderer.render(run.p.organization(), run.pid.toString(),
          run.attemptId.toString(), finishedAt);
      subject = mail.subject();
      body = mail.message();
    }
    try {
      if (!store.writeEnd(end, subject, body)) {
        end = new Store.End(run.attemptId, run.pid, finishedAt, "INTERRUPTED", "OFFBOARDED", run.revoked,
            run.failedRevocations, List.copyOf(run.disabled), run.failedAccounts, false, ANOTHER);
        store.writeEnd(end, null, null);
        LOG.info("attempt {}: another attempt completed first", run.attemptId);
        held = false;
      }
    } catch (StoreUnavailable e) {
      throw new KeepLock(new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE,
          "The store of the Offboarding service is unavailable; the recovery job records the attempt"));
    }
    return answer(run, outcomes, end, ok && held ? Store.QUEUED : null);
  }

  private Answer answer(Run run, List<CheckOutcome> outcomes, Store.End end, String outboxState) {
    AttemptRow row = new AttemptRow(run.attemptId, run.pid, run.caller.subject(), run.requestedAt, run.reason,
        AttemptJson.checks(outcomes), "STOPPED".equals(end.result()) ? null : run.forced, end.finishedAt(),
        end.result(), end.participantStatus(), end.revoked(), end.failedRevocations(), end.disabledUserIds(),
        end.failedAccounts(), end.recovered(), end.interruptionReason(), outboxState);
    ObjectNode body = AttemptJson.of(row);
    audit.recorded(body, run.ctx.operation());
    return new Answer(body, "/v1/participants/" + run.pid + "/offboardings/" + run.attemptId);
  }
}

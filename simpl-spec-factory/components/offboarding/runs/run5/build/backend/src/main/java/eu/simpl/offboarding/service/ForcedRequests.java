package eu.simpl.offboarding.service;

import eu.simpl.offboarding.clients.Participant;
import eu.simpl.offboarding.domain.CheckOutcome;
import eu.simpl.offboarding.domain.CheckRules;
import eu.simpl.offboarding.domain.Enums.Check;
import eu.simpl.offboarding.domain.Enums.Outcome;
import eu.simpl.offboarding.domain.Enums.ParticipantStatus;
import eu.simpl.offboarding.domain.WorkingDays;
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
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/** Forced off-boarding with four eyes (AD-20, F1 to F4, A29, A30, A36, D112, D131, D132, D146). */
@Service
public class ForcedRequests {
  private final OffboardingService offboarding;
  private final Store store;
  private final DomainClock clock;
  private final Settings settings;

  public ForcedRequests(OffboardingService offboarding, Store store, DomainClock clock, Settings settings) {
    this.offboarding = offboarding;
    this.store = store;
    this.clock = clock;
    this.settings = settings;
  }

  /** D146: a PENDING request whose expiresAt has passed shows EXPIRED at once. */
  public static String effectiveState(Store.Forced f, Instant now) {
    if ("PENDING".equals(f.state()) && !f.expiresAt().isAfter(now)) {
      return "EXPIRED";
    }
    return f.state();
  }

  public OffboardingService.Answer create(Caller caller, UUID pid, String reason, Ctx ctx) {
    Participant p = offboarding.readParticipant(pid, ctx);
    return storeCall(() -> {
      Instant now = clock.now();
      if (store.locked(pid) || pending(pid, now)) {
        throw new ApiException(ProblemType.RESOURCE_IN_USE,
            "A forced off-boarding request for this participant is already pending or an attempt is running");
      }
      if (p.status() != ParticipantStatus.ACTIVE || p.authority()) {
        throw new ApiException(ProblemType.INVALID_STATE, "The participant cannot be forced in its current state");
      }
      Optional<AttemptRow> latest = store.latest(pid);
      if (latest.isEmpty() || !"STOPPED".equals(latest.get().result())
          || !CheckRules.forceable(outcomes(latest.get().checks()))) {
        throw new ApiException(ProblemType.INVALID_STATE,
            "Only an attempt stopped by checks that could not be performed can be forced");
      }
      Instant expires = WorkingDays.expiry(now, settings.timeZone, settings.expiryWorkingDays, settings.fixedExpiry);
      Store.Forced f = new Store.Forced(UUID.randomUUID(), pid, "PENDING", reason, latest.get().id(),
          caller.subject(), now, expires, null, null, null);
      if (!store.insertForced(f, now)) {
        throw new ApiException(ProblemType.RESOURCE_IN_USE,
            "A forced off-boarding request for this participant is already pending");
      }
      return new OffboardingService.Answer(AttemptJson.forced(f, "PENDING"),
          "/v1/participants/" + pid + "/forcedOffboardingRequests/" + f.id());
    });
  }

  private boolean pending(UUID pid, Instant now) {
    return store.forcedOf(pid).stream().anyMatch(f -> "PENDING".equals(effectiveState(f, now)));
  }

  public ObjectNode list(UUID pid, Set<String> states, Ctx ctx) {
    offboarding.readParticipant(pid, ctx);
    return storeCall(() -> {
      Instant now = clock.now();
      ObjectNode out = Json.object();
      ArrayNode items = out.putArray("items");
      for (Store.Forced f : store.forcedOf(pid)) {
        String state = effectiveState(f, now);
        if (states.isEmpty() || states.contains(state)) {
          items.add(AttemptJson.forced(f, state));
        }
      }
      return out;
    });
  }

  public ObjectNode cancel(Caller caller, UUID pid, UUID rid, Ctx ctx) {
    offboarding.readParticipant(pid, ctx);
    return storeCall(() -> {
      Store.Forced f = find(pid, rid);
      Instant now = clock.now();
      if (!"PENDING".equals(effectiveState(f, now))
          || !store.transition(rid, "CANCELLED", caller.subject(), null, now)) {
        throw new ApiException(ProblemType.INVALID_STATE, "The request is not pending");
      }
      return AttemptJson.forced(find(pid, rid), "CANCELLED");
    });
  }

  public OffboardingService.Answer confirm(Caller caller, UUID pid, UUID rid, Ctx ctx) {
    Participant p = offboarding.readParticipant(pid, ctx);
    Store.Forced f = storeCall(() -> {
      Store.Forced r = find(pid, rid);
      if (!"PENDING".equals(effectiveState(r, clock.now()))) {
        throw new ApiException(ProblemType.INVALID_STATE, "The request is not pending");
      }
      if (store.locked(pid)) {
        throw new ApiException(ProblemType.RESOURCE_IN_USE, "An off-boarding of this participant is already running");
      }
      return r;
    });
    if (caller.subject().equals(f.requestedBy())) {
      throw new ApiException(ProblemType.SAME_OPERATOR, "A second operator must confirm this request");
    }
    if (p.status() != ParticipantStatus.ACTIVE || p.authority()) {
      throw new ApiException(ProblemType.INVALID_STATE, "The participant is no longer active");
    }
    return offboarding.confirmed(offboarding.newRun(caller, p, pid, ctx, f.reason()), f);
  }

  private Store.Forced find(UUID pid, UUID rid) {
    return store.forced(pid, rid).orElseThrow(() ->
        new ApiException(ProblemType.RESOURCE_NOT_FOUND, "The forced off-boarding request does not exist"));
  }

  static List<CheckOutcome> outcomes(JsonNode checks) {
    List<CheckOutcome> out = new ArrayList<>();
    if (checks != null) {
      for (JsonNode c : checks) {
        JsonNode count = c.get("activeCount");
        out.add(new CheckOutcome(Check.valueOf(c.get("check").asString()), Outcome.valueOf(c.get("outcome").asString()),
            count == null ? null : count.asInt()));
      }
    }
    return out;
  }

  private static <T> T storeCall(java.util.function.Supplier<T> s) {
    try {
      return s.get();
    } catch (StoreUnavailable e) {
      throw new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE, "The store of the Offboarding service is unavailable");
    }
  }
}

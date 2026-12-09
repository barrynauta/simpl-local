package eu.simpl.offboarding.service;

import eu.simpl.offboarding.domain.CheckOutcome;
import eu.simpl.offboarding.store.AttemptRow;
import eu.simpl.offboarding.store.Store;
import eu.simpl.offboarding.support.Json;
import java.util.List;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/** Builds the Offboarding schema of offboarding-v1.yaml (no member it does not declare, D156). */
public final class AttemptJson {
  private AttemptJson() {}

  public static ArrayNode checks(List<CheckOutcome> checks) {
    ArrayNode a = Json.array();
    for (CheckOutcome c : checks) {
      ObjectNode n = a.addObject();
      n.put("check", c.check().name());
      n.put("outcome", c.outcome().name());
      if (c.activeCount() != null) {
        n.put("activeCount", c.activeCount());
      }
    }
    return a;
  }

  public static String notification(String result, String outboxState, String interruptionReason) {
    boolean completed = "COMPLETED".equals(result) || "FORCED".equals(result);
    if (!completed) {
      return "NOT_APPLICABLE";
    }
    if (outboxState == null) {
      return "NO_ADDRESS";
    }
    return switch (outboxState) {
      case Store.SENT -> "SENT";
      case Store.QUEUED, Store.HELD -> "QUEUED";
      default -> "NOT_APPLICABLE";
    };
  }

  public static ObjectNode of(AttemptRow r) {
    ObjectNode n = Json.object();
    n.put("id", r.id().toString());
    ObjectNode p = n.putObject("participant");
    p.put("id", r.participantId().toString());
    p.put("status", r.participantStatus());
    n.put("requestedBy", r.requestedBy());
    n.put("requestedAt", r.requestedAt().toString());
    n.put("finishedAt", r.finishedAt().toString());
    n.put("reason", r.reason());
    n.put("result", r.result());
    n.set("checks", r.checks() == null ? Json.array() : r.checks());
    n.put("revokedCredentials", r.revokedCredentials());
    n.put("failedRevocations", r.failedRevocations());
    n.put("disabledAccounts", r.disabledUserIds().size());
    ArrayNode ids = n.putArray("disabledUserIds");
    r.disabledUserIds().forEach(ids::add);
    n.put("failedAccounts", r.failedAccounts());
    n.put("notification", notification(r.result(), r.outboxState(), r.interruptionReason()));
    if (r.recovered()) {
      n.put("recovered", true);
    }
    JsonNode f = r.forcedRequest();
    if (f != null && f.isObject()) {
      n.set("forcedRequest", f);
    }
    if (r.interruptionReason() != null) {
      n.put("interruptionReason", r.interruptionReason());
    }
    return n;
  }

  public static ObjectNode forced(Store.Forced f, String effectiveState) {
    ObjectNode n = Json.object();
    n.put("id", f.id().toString());
    n.put("participantId", f.participantId().toString());
    n.put("state", effectiveState);
    n.put("reason", f.reason());
    n.put("basedOnOffboardingId", f.basedOn().toString());
    n.put("requestedBy", f.requestedBy());
    n.put("requestedAt", f.requestedAt().toString());
    n.put("expiresAt", f.expiresAt().toString());
    if ("CONFIRMED".equals(effectiveState)) {
      if (f.confirmedBy() != null) {
        n.put("confirmedBy", f.confirmedBy());
      }
      if (f.offboardingId() != null) {
        n.put("offboardingId", f.offboardingId().toString());
      }
    }
    if ("CANCELLED".equals(effectiveState) && f.cancelledBy() != null) {
      n.put("cancelledBy", f.cancelledBy());
    }
    return n;
  }
}

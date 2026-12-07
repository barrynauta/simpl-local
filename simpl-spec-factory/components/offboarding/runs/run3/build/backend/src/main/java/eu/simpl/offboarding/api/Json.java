package eu.simpl.offboarding.api;

import eu.simpl.offboarding.domain.Model.CheckOutcome;
import eu.simpl.offboarding.store.Attempt;
import eu.simpl.offboarding.store.ForcedRequest;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The wire shapes of offboarding-v1.yaml (Offboarding, ForcedOffboardingRequest). */
@Component
public class Json {

    public Map<String, Object> attemptMap(Attempt a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.id());
        m.put("participant", Map.of("id", a.participantId(), "status", a.participantStatus().name()));
        m.put("requestedBy", a.requestedBy());
        m.put("requestedAt", time(a.requestedAt()));
        m.put("finishedAt", time(a.finishedAt().isBefore(a.requestedAt()) ? a.requestedAt() : a.finishedAt()));
        m.put("reason", a.reason());
        m.put("result", a.result().name());
        m.put("checks", checks(a.checks()));
        m.put("revokedCredentials", a.revokedCredentials());
        m.put("failedRevocations", a.failedRevocations());
        m.put("disabledAccounts", a.disabledUserIds().size());
        m.put("disabledUserIds", a.disabledUserIds());
        m.put("failedAccounts", a.failedAccounts());
        m.put("notification", a.notification().name());
        if (a.recovered()) {
            m.put("recovered", true);
        }
        if (a.forcedRequest() != null) {
            m.put("forcedRequest", Map.of("id", a.forcedRequest().id(), "requestedBy", a.forcedRequest().requestedBy(),
                    "confirmedBy", a.forcedRequest().confirmedBy(), "reason", a.forcedRequest().reason()));
        }
        if (a.interruptionReason() != null) {
            m.put("interruptionReason", a.interruptionReason());
        }
        return m;
    }

    private static List<Map<String, Object>> checks(List<CheckOutcome> checks) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (CheckOutcome c : checks) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("check", c.check().name());
            m.put("outcome", c.outcome().name());
            if (c.activeCount() != null) {
                m.put("activeCount", c.activeCount());
            }
            out.add(m);
        }
        return out;
    }

    public Map<String, Object> requestMap(ForcedRequest r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.id());
        m.put("participantId", r.participantId());
        m.put("state", r.state().name());
        m.put("reason", r.reason());
        m.put("basedOnOffboardingId", r.basedOn());
        m.put("requestedBy", r.requestedBy());
        m.put("requestedAt", time(r.requestedAt()));
        m.put("expiresAt", time(r.expiresAt()));
        if (r.confirmedBy() != null) {
            m.put("confirmedBy", r.confirmedBy());
        }
        if (r.offboardingId() != null) {
            m.put("offboardingId", r.offboardingId());
        }
        if (r.cancelledBy() != null) {
            m.put("cancelledBy", r.cancelledBy());
        }
        return m;
    }

    static String time(Instant i) {
        return i.truncatedTo(ChronoUnit.MILLIS).toString();
    }
}

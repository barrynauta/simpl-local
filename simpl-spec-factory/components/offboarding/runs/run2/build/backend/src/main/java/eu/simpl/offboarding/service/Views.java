package eu.simpl.offboarding.service;

import eu.simpl.offboarding.domain.Types.ForcedRequestState;
import eu.simpl.offboarding.store.Json;
import eu.simpl.offboarding.store.Records.Attempt;
import eu.simpl.offboarding.store.Records.EndEntry;
import eu.simpl.offboarding.store.Records.ForcedRequest;
import eu.simpl.offboarding.store.Records.StartEntry;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Maps store records to the wire format of offboarding-v1.yaml. */
public final class Views {

    private Views() {
    }

    /** The Offboarding schema. */
    public static Map<String, Object> attempt(Attempt a) {
        StartEntry s = a.start();
        EndEntry e = a.end();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.id().toString());
        Map<String, Object> participant = new LinkedHashMap<>();
        participant.put("id", s.participantId().toString());
        participant.put("status", e.participantStatus().name());
        m.put("participant", participant);
        m.put("requestedBy", s.requestedBy());
        m.put("requestedAt", s.requestedAt().toString());
        m.put("finishedAt", e.finishedAt().toString());
        m.put("reason", s.reason());
        m.put("result", e.result().name());
        m.put("checks", Json.checksToMaps(s.checks()));
        m.put("revokedCredentials", e.revokedCredentials());
        m.put("failedRevocations", e.failedRevocations());
        m.put("disabledAccounts", e.disabledUserIds().size());
        m.put("disabledUserIds", e.disabledUserIds().stream().map(UUID::toString).toList());
        m.put("failedAccounts", e.failedAccounts());
        m.put("notification", a.notification().name());
        if (e.recovered()) {
            m.put("recovered", true);
        }
        if (s.forcedRequest() != null) {
            m.put("forcedRequest", Json.forcedToMap(s.forcedRequest()));
        }
        if (e.interruptionReason() != null) {
            m.put("interruptionReason", e.interruptionReason());
        }
        return m;
    }

    /** The ForcedOffboardingRequest schema, with the state as seen now. */
    public static Map<String, Object> forced(ForcedRequest r, Instant now) {
        ForcedRequestState state = r.effectiveState(now);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.id().toString());
        m.put("participantId", r.participantId().toString());
        m.put("state", state.name());
        m.put("reason", r.reason());
        m.put("basedOnOffboardingId", r.basedOnOffboardingId().toString());
        m.put("requestedBy", r.requestedBy());
        m.put("requestedAt", r.requestedAt().toString());
        m.put("expiresAt", r.expiresAt().toString());
        if (state == ForcedRequestState.CONFIRMED) {
            if (r.confirmedBy() != null) {
                m.put("confirmedBy", r.confirmedBy());
            }
            if (r.offboardingId() != null) {
                m.put("offboardingId", r.offboardingId().toString());
            }
        }
        if (state == ForcedRequestState.CANCELLED && r.cancelledBy() != null) {
            m.put("cancelledBy", r.cancelledBy());
        }
        return m;
    }
}

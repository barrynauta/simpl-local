package eu.simpl.offboarding.store;

import eu.simpl.offboarding.domain.CheckOutcome;
import eu.simpl.offboarding.domain.Types.NotificationState;
import eu.simpl.offboarding.domain.Types.ParticipantStatus;
import eu.simpl.offboarding.domain.Types.Result;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** One recorded off-boarding attempt (schema Offboarding of offboarding-v1.yaml, class Offboarding of the CDM). */
public record AttemptRecord(UUID id, UUID participantId, ParticipantStatus participantStatus, String requestedBy,
                            Instant requestedAt, Instant finishedAt, String reason, Result result, List<CheckOutcome> checks,
                            int revokedCredentials, int failedRevocations, List<String> disabledUserIds, int failedAccounts,
                            NotificationState notification, boolean recovered, ForcedSummary forcedRequest,
                            String interruptionReason) {

    public AttemptRecord {
        checks = List.copyOf(checks);
        disabledUserIds = List.copyOf(disabledUserIds);
    }

    /** forcedRequest of a forced attempt. */
    public record ForcedSummary(UUID id, String requestedBy, String confirmedBy, String reason) {
    }

    public AttemptRecord withNotification(NotificationState state) {
        return new AttemptRecord(id, participantId, participantStatus, requestedBy, requestedAt, finishedAt, reason, result,
                checks, revokedCredentials, failedRevocations, disabledUserIds, failedAccounts, state, recovered,
                forcedRequest, interruptionReason);
    }

    /** The JSON body, members as the contract names them; optional members only when present. */
    public Map<String, Object> toJson() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", id.toString());
        body.put("participant", Map.of("id", participantId.toString(), "status", participantStatus.name()));
        body.put("requestedBy", requestedBy);
        body.put("requestedAt", requestedAt.toString());
        body.put("finishedAt", finishedAt.toString());
        body.put("reason", reason);
        body.put("result", result.name());
        body.put("checks", checks.stream().map(AttemptRecord::checkJson).toList());
        body.put("revokedCredentials", revokedCredentials);
        body.put("failedRevocations", failedRevocations);
        body.put("disabledAccounts", disabledUserIds.size());
        body.put("disabledUserIds", disabledUserIds);
        body.put("failedAccounts", failedAccounts);
        body.put("notification", notification.name());
        if (recovered) {
            body.put("recovered", true);
        }
        if (forcedRequest != null) {
            Map<String, Object> forced = new LinkedHashMap<>();
            forced.put("id", forcedRequest.id().toString());
            forced.put("requestedBy", forcedRequest.requestedBy());
            forced.put("confirmedBy", forcedRequest.confirmedBy());
            forced.put("reason", forcedRequest.reason());
            body.put("forcedRequest", forced);
        }
        if (interruptionReason != null) {
            body.put("interruptionReason", interruptionReason);
        }
        return body;
    }

    static Map<String, Object> checkJson(CheckOutcome c) {
        Map<String, Object> check = new LinkedHashMap<>();
        check.put("check", c.check().name());
        check.put("outcome", c.outcome().name());
        if (c.activeCount() != null) {
            check.put("activeCount", c.activeCount());
        }
        return check;
    }
}

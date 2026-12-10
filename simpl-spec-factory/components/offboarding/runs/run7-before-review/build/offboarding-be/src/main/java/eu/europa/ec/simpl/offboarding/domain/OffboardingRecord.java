package eu.europa.ec.simpl.offboarding.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import eu.europa.ec.simpl.offboarding.domain.Enums.NotificationState;
import eu.europa.ec.simpl.offboarding.domain.Enums.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.Enums.Result;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** One recorded off-boarding attempt, the Offboarding schema of offboarding-v1.yaml. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OffboardingRecord(
        UUID id,
        ParticipantState participant,
        String requestedBy,
        Instant requestedAt,
        Instant finishedAt,
        String reason,
        Result result,
        List<CheckOutcome> checks,
        int revokedCredentials,
        int failedRevocations,
        int disabledAccounts,
        List<String> disabledUserIds,
        int failedAccounts,
        NotificationState notification,
        Boolean recovered,
        ForcedRequestSummary forcedRequest,
        String interruptionReason) {

    public static final String ANOTHER_ATTEMPT_COMPLETED = "ANOTHER_ATTEMPT_COMPLETED";

    /** The participant and its status when the attempt ended. */
    public record ParticipantState(UUID id, ParticipantStatus status) {}

    /** The forced request of a forced attempt. */
    public record ForcedRequestSummary(UUID id, String requestedBy, String confirmedBy, String reason) {}

    public OffboardingRecord withNotification(NotificationState state) {
        return new OffboardingRecord(
                id,
                participant,
                requestedBy,
                requestedAt,
                finishedAt,
                reason,
                result,
                checks,
                revokedCredentials,
                failedRevocations,
                disabledAccounts,
                disabledUserIds,
                failedAccounts,
                state,
                recovered,
                forcedRequest,
                interruptionReason);
    }
}

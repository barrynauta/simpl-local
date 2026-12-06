package eu.simpl.offboarding.store;

import eu.simpl.offboarding.domain.Model.CheckOutcome;
import eu.simpl.offboarding.domain.Model.ForcedSummary;
import eu.simpl.offboarding.domain.Model.NotificationState;
import eu.simpl.offboarding.domain.Model.ParticipantStatus;
import eu.simpl.offboarding.domain.Model.Result;

import java.time.Instant;
import java.util.List;

/** One recorded off-boarding attempt (Offboarding schema): its start and end entry together. */
public record Attempt(String id, String participantId, ParticipantStatus participantStatus, String requestedBy,
                      Instant requestedAt, Instant finishedAt, String reason, Result result,
                      List<CheckOutcome> checks, int revokedCredentials, int failedRevocations,
                      List<String> disabledUserIds, int failedAccounts, NotificationState notification,
                      boolean recovered, ForcedSummary forcedRequest, String interruptionReason) {
}

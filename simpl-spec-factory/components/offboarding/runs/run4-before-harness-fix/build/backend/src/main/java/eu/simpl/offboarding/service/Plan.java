package eu.simpl.offboarding.service;

import eu.simpl.offboarding.clients.Deadline;
import eu.simpl.offboarding.domain.Participant;
import eu.simpl.offboarding.store.AttemptRecord.ForcedSummary;
import java.time.Instant;
import java.util.UUID;

/** Everything one attempt needs: the participant as read, the operator, the reason and the deadlines (M6). */
public record Plan(UUID id, Participant participant, Operator operator, String reason, Instant requestedAt,
                   Deadline checksDeadline, Deadline callDeadline, ForcedSummary forced, String correlationId) {

    /** The caller: the token subject and the raw token (only for the token exchange, never forwarded). */
    public record Operator(String userId, String token) {
    }

    public UUID participantId() {
        return participant.id();
    }
}

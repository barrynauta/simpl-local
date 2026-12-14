package eu.europa.ec.simpl.offboarding.store;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** The e-mail outbox (AD-13, OB-R12): held with the start entry, released with the end entry. */
public interface OutboxStore {

    /**
     * A held entry for the notice of an attempt.
     *
     * @param eventId event id of the message (D140)
     * @param attemptId the attempt
     * @param participantId the participant
     * @param recipient applicantEmail
     * @param organization organisation name for rendering
     * @param correlationId correlation id of the call
     * @param traceparent trace context of the call
     */
    record Held(
            UUID eventId,
            UUID attemptId,
            UUID participantId,
            String recipient,
            String organization,
            String correlationId,
            String traceparent) {}

    /**
     * What happens to the held entry when the attempt ends.
     *
     * @param attemptId the attempt
     * @param release true to queue it, false to drop it
     * @param subject rendered subject when released
     * @param message rendered body when released
     */
    record Release(UUID attemptId, boolean release, String subject, String message) {
        public static Release drop(UUID attemptId) {
            return new Release(attemptId, false, null, null);
        }
    }

    /**
     * A queued message.
     *
     * @param eventId event id
     * @param attemptId attempt id
     * @param recipient address
     * @param subject subject
     * @param message body
     * @param correlationId correlation id
     * @param traceparent trace context
     */
    record Queued(
            UUID eventId,
            UUID attemptId,
            String recipient,
            String subject,
            String message,
            String correlationId,
            String traceparent) {}

    /** Organisation stored with a held entry, for rendering at release by the recovery job. */
    String organizationOf(UUID attemptId);

    boolean heldFor(UUID attemptId);

    /** State of the attempt's outbox entry (HELD, QUEUED, SENT, DROPPED), or null when there is none. */
    String stateOf(UUID attemptId);

    /** Claims queued entries, the least recently tried first (SKIP LOCKED), and hands them to the worker. */
    int relay(int limit, Instant now, java.util.function.Predicate<Queued> publisher);

    List<Queued> queued(int limit);
}

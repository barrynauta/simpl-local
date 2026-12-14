package eu.europa.ec.simpl.offboarding.store;

import eu.europa.ec.simpl.offboarding.domain.ForcedRequest;
import eu.europa.ec.simpl.offboarding.domain.RequestState;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Forced off-boarding requests (AD-20). */
public interface ForcedRequestStore {

    /**
     * Confirmation of a request, written with the attempt it starts.
     *
     * @param requestId the request
     * @param confirmedBy second operator
     * @param offboardingId the attempt it started
     */
    record Confirmation(UUID requestId, String confirmedBy, UUID offboardingId) {}

    /** Inserts a PENDING request; false when another request of the participant is pending. */
    boolean insertPending(ForcedRequest request);

    Optional<ForcedRequest> find(UUID participantId, UUID requestId);

    List<ForcedRequest> list(UUID participantId, int limit);

    boolean pendingExists(UUID participantId, Instant now);

    /** Moves PENDING to the target state when still pending; false otherwise. */
    boolean cancel(UUID participantId, UUID requestId, String cancelledBy, Instant now);

    /** Writes EXPIRED for every PENDING request whose expiresAt has passed; returns how many. */
    int expire(Instant now);

    /** Writes EXPIRED for the participant's passed requests. */
    void expireFor(UUID participantId, Instant now);

    RequestState stateOf(UUID requestId);
}

package eu.europa.ec.simpl.offboarding.store;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

/** The per-participant lock in the shared store (AD-16, C19): expires, carries an owner token. */
public interface LockStore {

    /** Takes the lock; empty when another owner holds a lock that has not expired. */
    Optional<UUID> tryAcquire(UUID participantId, Duration ttl);

    /** Releases the lock only when the token still owns it. */
    void release(UUID participantId, UUID token);

    boolean isHeld(UUID participantId);
}

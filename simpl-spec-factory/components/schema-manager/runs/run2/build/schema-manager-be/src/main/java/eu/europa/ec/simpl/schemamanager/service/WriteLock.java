package eu.europa.ec.simpl.schemamanager.service;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Serialises the check-and-store step of every schema write (D54), so that 'one key' and 'at most
 * one PUBLISHED schema per scope' hold under concurrent requests. It guards one backend instance;
 * see DEVIATIONS.md (ARCH-07) for more replicas.
 */
public class WriteLock {

    private final ReentrantLock lock = new ReentrantLock(true);
    private final Duration timeout;

    /** @param timeout longest wait for the lock */
    public WriteLock(Duration timeout) {
        this.timeout = timeout;
    }

    /**
     * @return the held lock, to release with try-with-resources
     * @throws IllegalStateException when the lock is not free within the timeout
     */
    public Held acquire() {
        try {
            if (!lock.tryLock(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                throw new IllegalStateException("The write lock was not free within " + timeout);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for the write lock", e);
        }
        return lock::unlock;
    }

    /** A held lock. */
    @FunctionalInterface
    public interface Held extends AutoCloseable {
        @Override
        void close();
    }
}

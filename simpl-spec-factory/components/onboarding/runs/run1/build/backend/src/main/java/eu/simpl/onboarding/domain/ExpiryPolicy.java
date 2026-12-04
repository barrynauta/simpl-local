package eu.simpl.onboarding.domain;

import java.time.Duration;
import java.time.Instant;

/**
 * Expiry of IN_PROGRESS requests (decision D12). The length of one HOUR is configurable
 * (ONBOARDING_EXPIRY_HOUR_LENGTH, decision E6); DAY and YEAR are 24 and 8760 of it.
 */
public final class ExpiryPolicy {

    public static final String EXPIRY_CAUSE = "Closed due to inactivity";
    public static final int MIN_TIMEFRAME = 1;
    public static final int MAX_TIMEFRAME = 1000;

    private ExpiryPolicy() {}

    /**
     * Computes the length of a timeframe.
     *
     * @param timeframe the count of units, 1 to 1000
     * @param unit the unit
     * @param hourLength the configured length of one HOUR
     * @return the duration
     */
    public static Duration length(long timeframe, ExpirationTimeUnit unit, Duration hourLength) {
        return hourLength.multipliedBy(timeframe).multipliedBy(unit.hours());
    }

    /**
     * Computes the expiry instant of a request.
     *
     * @param lastStatusUpdate the last status change
     * @param timeframe the count of units
     * @param unit the unit
     * @param hourLength the configured length of one HOUR
     * @return the instant from which the request has expired
     */
    public static Instant expiresAt(
            Instant lastStatusUpdate, long timeframe, ExpirationTimeUnit unit, Duration hourLength) {
        return lastStatusUpdate.plus(length(timeframe, unit, hourLength));
    }

    /**
     * Tells whether a request has expired. Only IN_PROGRESS requests expire.
     *
     * @param status the current status
     * @param lastStatusUpdate the last status change
     * @param timeframe the count of units
     * @param unit the unit
     * @param hourLength the configured length of one HOUR
     * @param now the current time
     * @return true when the request must be rejected by the expiry job
     */
    public static boolean isExpired(
            OnboardingStatus status,
            Instant lastStatusUpdate,
            long timeframe,
            ExpirationTimeUnit unit,
            Duration hourLength,
            Instant now) {
        if (status != OnboardingStatus.IN_PROGRESS) {
            return false;
        }
        return !now.isBefore(expiresAt(lastStatusUpdate, timeframe, unit, hourLength));
    }

    /**
     * Checks the range of a timeframe value.
     *
     * @param timeframe the value
     * @return true when 1 to 1000
     */
    public static boolean isValidTimeframe(long timeframe) {
        return timeframe >= MIN_TIMEFRAME && timeframe <= MAX_TIMEFRAME;
    }
}

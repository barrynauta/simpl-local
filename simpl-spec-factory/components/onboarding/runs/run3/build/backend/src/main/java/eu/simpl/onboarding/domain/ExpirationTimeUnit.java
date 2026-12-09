package eu.simpl.onboarding.domain;

import java.time.Duration;

/** Expiration time unit (D12, E6): HOUR, DAY = 24 hours, YEAR = 8760 hours. */
public enum ExpirationTimeUnit {
    HOUR(1),
    DAY(24),
    YEAR(8760);

    private final long hours;

    ExpirationTimeUnit(long hours) {
        this.hours = hours;
    }

    public long hours() {
        return hours;
    }

    /** Length of a timeframe given the configured length of one hour (ONBOARDING_EXPIRY_HOUR_LENGTH). */
    public Duration lengthOf(long amount, Duration hourLength) {
        return hourLength.multipliedBy(amount).multipliedBy(hours);
    }
}

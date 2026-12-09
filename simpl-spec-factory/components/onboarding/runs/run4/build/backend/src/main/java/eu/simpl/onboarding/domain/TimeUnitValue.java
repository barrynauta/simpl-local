package eu.simpl.onboarding.domain;

import java.time.Duration;

/** Expiration time unit (D12): HOUR, DAY, YEAR, with YEAR = 365.2425 days (D12 settled). */
public enum TimeUnitValue {
    HOUR, DAY, YEAR;

    /** Length of {@code amount} units, given the configured length of one hour (test knob, E6). */
    public Duration of(long amount, Duration hourLength) {
        long hourNanos = hourLength.toNanos();
        return switch (this) {
            case HOUR -> Duration.ofNanos(Math.multiplyExact(hourNanos, amount));
            case DAY -> Duration.ofNanos(Math.multiplyExact(Math.multiplyExact(hourNanos, 24L), amount));
            case YEAR -> Duration.ofNanos((long) (hourNanos * 24d * 365.2425d * amount));
        };
    }
}

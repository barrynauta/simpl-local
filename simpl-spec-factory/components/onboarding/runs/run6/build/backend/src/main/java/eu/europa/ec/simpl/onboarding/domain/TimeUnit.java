package eu.europa.ec.simpl.onboarding.domain;

import java.time.Duration;

/** Unit of an expiration timeframe (D12): HOUR, DAY, YEAR with YEAR = 365.2425 days. */
public enum TimeUnit {
    HOUR(1.0),
    DAY(24.0),
    YEAR(24.0 * 365.2425);

    private final double hours;

    TimeUnit(double hours) {
        this.hours = hours;
    }

    /**
     * Length of an amount of this unit.
     *
     * @param amount the timeframe, 0 to 1000
     * @param hourLength the length of one HOUR (PT1H in production, a test knob otherwise, E6)
     * @return the duration
     */
    public Duration length(long amount, Duration hourLength) {
        double nanos = hourLength.toNanos() * hours * amount;
        return Duration.ofNanos(Math.round(nanos));
    }
}

package eu.simpl.onboarding.domain;

/** Unit of the expiration timeframe (decision D12): HOUR = 1, DAY = 24 and YEAR = 8760 hours. */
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
}

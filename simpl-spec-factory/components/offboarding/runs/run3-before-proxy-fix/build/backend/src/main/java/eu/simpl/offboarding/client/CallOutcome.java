package eu.simpl.offboarding.client;

/** One try of a check call: a usable count, a transient failure (retried) or a final failure (not retried). */
public record CallOutcome(Kind kind, Integer count, boolean breakerFailure) {
    public enum Kind { OK, TRANSIENT, FINAL }

    public static CallOutcome ok(int count) {
        return new CallOutcome(Kind.OK, count, false);
    }

    public static CallOutcome transientFailure() {
        return new CallOutcome(Kind.TRANSIENT, null, true);
    }

    public static CallOutcome finalFailure(boolean breakerFailure) {
        return new CallOutcome(Kind.FINAL, null, breakerFailure);
    }

    /** C5, C7: 502, 503 and 504 are retried; any other non-200 answer is final; 5xx counts for the breaker. */
    public static CallOutcome forStatus(int status) {
        if (status == 502 || status == 503 || status == 504) {
            return transientFailure();
        }
        return finalFailure(status >= 500);
    }
}

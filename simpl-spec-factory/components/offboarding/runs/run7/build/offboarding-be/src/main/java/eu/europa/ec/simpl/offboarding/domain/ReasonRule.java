package eu.europa.ec.simpl.offboarding.domain;

/** The reason rule of V1: 20 to 2000 characters, not only white space. */
public final class ReasonRule {
    public static final int MIN = 20;
    public static final int MAX = 2000;

    private ReasonRule() {}

    /** Returns null when the reason is valid, else the problem detail. */
    public static String check(String reason) {
        if (reason == null) {
            return "Member 'reason' is required";
        }
        int length = reason.codePointCount(0, reason.length());
        if (length < MIN || length > MAX) {
            return "Member 'reason' must have 20 to 2000 characters";
        }
        if (reason.strip().isEmpty()) {
            return "Member 'reason' must not be only spaces";
        }
        return null;
    }
}

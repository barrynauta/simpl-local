package eu.europa.ec.simpl.offboarding.domain;

/** The operator's reason (V1): 20 to 2000 characters, not only white space. */
public final class ReasonRule {

    public static final int MIN = 20;
    public static final int MAX = 2000;

    private ReasonRule() {}

    /** Returns null when the reason is valid, otherwise the occurrence message. */
    public static String violation(String reason) {
        if (reason == null) {
            return "The reason is required";
        }
        int length = reason.codePointCount(0, reason.length());
        if (length < MIN || length > MAX) {
            return "The reason must have 20 to 2000 characters";
        }
        if (reason.codePoints().allMatch(Character::isWhitespace)) {
            return "The reason must not be only spaces";
        }
        return null;
    }
}

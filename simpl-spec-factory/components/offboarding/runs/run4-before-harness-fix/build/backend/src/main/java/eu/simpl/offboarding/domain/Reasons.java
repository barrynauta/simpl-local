package eu.simpl.offboarding.domain;

import java.util.Optional;
import java.util.regex.Pattern;

/** Validation of the operator's reason (V1, m28): 20 to 2000 characters, not only white space. */
public final class Reasons {

    public static final int MIN = 20;
    public static final int MAX = 2000;
    private static final Pattern NON_SPACE = Pattern.compile("[^\\s\\u00A0\\u2007\\u202F\\uFEFF]", Pattern.UNICODE_CHARACTER_CLASS);

    private Reasons() {
    }

    /** Empty when valid, else the problem detail. */
    public static Optional<String> problem(String reason) {
        if (reason == null) {
            return Optional.of("Member 'reason' is required");
        }
        int length = reason.codePointCount(0, reason.length());
        if (length < MIN || length > MAX) {
            return Optional.of("Member 'reason' must have 20 to 2000 characters");
        }
        if (!NON_SPACE.matcher(reason).find()) {
            return Optional.of("Member 'reason' must not be only spaces");
        }
        return Optional.empty();
    }
}

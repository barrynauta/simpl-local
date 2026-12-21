package eu.simpl.contract.common.text;

import java.util.regex.Pattern;

/** The id patterns of D2, D36 and D67. */
public final class Patterns {

    /** contractNegotiationId and other ids (D2, D36). */
    public static final Pattern ID = Pattern.compile("^[A-Za-z0-9:-]{1,128}$");

    /** Participant ids such as consumerId, providerId and senderId (D67, SIMPL-S03). */
    public static final Pattern PARTICIPANT_ID = Pattern.compile("^[A-Za-z0-9:.%_-]{1,256}$");

    /** Lowercase hex SHA-256 (D9, D17). */
    public static final Pattern SHA256_HEX = Pattern.compile("^[0-9a-f]{64}$");

    public static final Pattern UUID =
            Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");

    private Patterns() {}

    public static boolean matches(Pattern pattern, String value) {
        return value != null && pattern.matcher(value).matches();
    }
}

package eu.simpl.contract.common;

import java.util.regex.Pattern;

/** The id patterns of D2, D36 and D67. */
public final class Patterns {

    private Patterns() {}

    /** contractNegotiationId and other connector ids (D2, D36). */
    public static final Pattern ID = Pattern.compile("^[A-Za-z0-9:-]{1,128}$");

    /** Participant ids (providerId, consumerId, senderId), D67. */
    public static final Pattern PARTICIPANT_ID = Pattern.compile("^[A-Za-z0-9:.%_-]{1,256}$");

    /** contractAgreementId (UUID, D2). */
    public static final Pattern UUID =
            Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");

    /** offer hash, SHA-256 lowercase hex (D17). */
    public static final Pattern HASH = Pattern.compile("^[0-9a-f]{64}$");
}

package eu.simpl.contract.manager.domain;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import tools.jackson.databind.JsonNode;

/**
 * The data checks 1 to 4 of D17 on a received usage contract VC, in their order: stored data present,
 * credentialSubject complete, credentialSubject equal to the record, validity period with 60 s skew.
 * Trust and signature (checks 5 and 6) need neighbours and run in the validation service.
 */
public final class CredentialChecks {

    public static final Duration CLOCK_SKEW = Duration.ofSeconds(60);
    static final List<String> SUBJECT_FIELDS =
            List.of("contractNegotiationId", "assetId", "providerId", "consumerId", "offerHash");

    private CredentialChecks() {}

    /**
     * @param ownSignedOffer on the Consumer side, its own usage contract VC (for offerHash); else null
     * @return the first failing reason, or empty when checks 1 to 4 pass
     */
    public static Optional<RejectionReason> check(
            UsageContract record, JsonNode credential, JsonNode ownSignedOffer, Instant now) {
        if (missingStoredData(record, ownSignedOffer)) {
            return Optional.of(RejectionReason.MISSING_CONTRACT_DATA);
        }
        JsonNode subject = subject(credential);
        if (subject == null || !complete(subject, record.side) || !datesReadable(credential)) {
            return Optional.of(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
        }
        if (!matches(record, subject, ownSignedOffer)) {
            return Optional.of(RejectionReason.PAYLOAD_INTEGRITY_MISMATCH);
        }
        if (!withinValidity(credential, now)) {
            return Optional.of(RejectionReason.CONTRACT_VALIDITY_ISSUE);
        }
        return Optional.empty();
    }

    static boolean missingStoredData(UsageContract record, JsonNode ownSignedOffer) {
        boolean missing = record.assetId == null
                || record.providerId == null
                || record.consumerId == null
                || record.offerHash == null;
        if (record.side == Side.CONSUMER) {
            missing = missing || ownSignedOffer == null || subject(ownSignedOffer) == null;
        }
        return missing;
    }

    /** credentialSubject as an object; an array gives its first element. */
    public static JsonNode subject(JsonNode credential) {
        if (credential == null) {
            return null;
        }
        JsonNode subject = credential.get("credentialSubject");
        if (subject != null && subject.isArray() && !subject.isEmpty()) {
            subject = subject.get(0);
        }
        return subject != null && subject.isObject() ? subject : null;
    }

    static boolean complete(JsonNode subject, Side side) {
        for (String field : SUBJECT_FIELDS) {
            if (text(subject, field) == null) {
                return false;
            }
        }
        return side != Side.CONSUMER || text(subject, "contractAgreementId") != null;
    }

    static boolean matches(UsageContract record, JsonNode subject, JsonNode ownSignedOffer) {
        boolean same = record.contractNegotiationId.equals(text(subject, "contractNegotiationId"))
                && record.assetId.equals(text(subject, "assetId"))
                && record.providerId.equals(text(subject, "providerId"))
                && record.consumerId.equals(text(subject, "consumerId"))
                && record.offerHash.equals(text(subject, "offerHash"));
        if (record.side == Side.CONSUMER) {
            String ownHash = text(subject(ownSignedOffer), "offerHash");
            same = same
                    && Objects.equals(ownHash, text(subject, "offerHash"))
                    && (record.contractAgreementId == null
                            || record.contractAgreementId.equalsIgnoreCase(text(subject, "contractAgreementId")));
        }
        return same;
    }

    static boolean datesReadable(JsonNode credential) {
        try {
            date(credential, "validFrom");
            date(credential, "validUntil");
            return true;
        } catch (DateTimeParseException | IllegalArgumentException e) {
            return false;
        }
    }

    static boolean withinValidity(JsonNode credential, Instant now) {
        Instant from = date(credential, "validFrom");
        Instant until = date(credential, "validUntil");
        boolean started = from == null || from.minus(CLOCK_SKEW).isBefore(now);
        boolean notEnded = until == null || until.plus(CLOCK_SKEW).isAfter(now);
        return started && notEnded;
    }

    /** @throws IllegalArgumentException when the field is present but not an RFC 3339 date-time */
    public static Instant date(JsonNode credential, String field) {
        JsonNode value = credential == null ? null : credential.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        if (!value.isString()) {
            throw new IllegalArgumentException(field + " is not a string");
        }
        return OffsetDateTime.parse(value.stringValue()).toInstant();
    }

    /** The issuer DID: a string, or the id of an issuer object. */
    public static String issuer(JsonNode credential) {
        JsonNode issuer = credential.get("issuer");
        if (issuer != null && issuer.isObject()) {
            issuer = issuer.get("id");
        }
        return issuer != null && issuer.isString() ? issuer.stringValue() : null;
    }

    public static String text(JsonNode node, String field) {
        if (node == null) {
            return null;
        }
        JsonNode value = node.get(field);
        return value != null && value.isString() && !value.stringValue().isEmpty() ? value.stringValue() : null;
    }
}

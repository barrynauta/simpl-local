package eu.simpl.contract.manager.domain;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * The local checks of a received usage contract VC, in the order of D17: stored data, schema, payload integrity,
 * validity and the trusted issuer list. The remote checks (credential status, signature, existing usage contract)
 * follow in the validation service.
 */
public final class CredentialChecks {

    public static final Duration CLOCK_SKEW = Duration.ofSeconds(60);
    static final List<String> SUBJECT_FIELDS =
            List.of("contractNegotiationId", "assetId", "providerId", "consumerId", "offerHash");

    private CredentialChecks() {}

    public static Optional<RejectionReason> check(
            UsageContract record, ObjectNode credential, Instant now, Set<String> trustedIssuers) {
        if (missingStoredData(record)) {
            return Optional.of(RejectionReason.MISSING_CONTRACT_DATA);
        }
        ObjectNode subject = subject(credential);
        if (subject == null || !schemaValid(credential, subject)) {
            return Optional.of(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
        }
        if (!payloadMatches(record, subject)) {
            return Optional.of(RejectionReason.PAYLOAD_INTEGRITY_MISMATCH);
        }
        if (!withinValidity(credential, now)) {
            return Optional.of(RejectionReason.CONTRACT_VALIDITY_ISSUE);
        }
        String issuer = issuer(credential);
        if (issuer == null || !trustedIssuers.contains(issuer)) {
            return Optional.of(RejectionReason.trustIssue(record.getSide()));
        }
        return Optional.empty();
    }

    static boolean missingStoredData(UsageContract record) {
        boolean common =
                record.getAssetId() == null || record.getProviderId() == null || record.getConsumerId() == null;
        if (record.isProvider()) {
            return common || record.getHash() == null;
        }
        return common || ownOfferHash(record) == null;
    }

    /** The offerHash of the Consumer's own signed usage contract offer, kept with the record. */
    static String ownOfferHash(UsageContract record) {
        String own = record.getConsumerCredential();
        if (own == null) {
            return null;
        }
        return Vc.subjectField(own, "offerHash");
    }

    public static ObjectNode subject(JsonNode credential) {
        JsonNode subject = credential.get("credentialSubject");
        if (subject != null && subject.isArray() && subject.size() == 1) {
            subject = subject.get(0);
        }
        return subject instanceof ObjectNode object ? object : null;
    }

    static boolean schemaValid(ObjectNode credential, ObjectNode subject) {
        for (String field : SUBJECT_FIELDS) {
            JsonNode value = subject.get(field);
            if (value == null || !value.isString() || value.stringValue().isBlank()) {
                return false;
            }
        }
        JsonNode agreement = subject.get("contractAgreementId");
        if (agreement != null && !agreement.isString()) {
            return false;
        }
        return dateOrAbsent(credential, "validFrom") && dateOrAbsent(credential, "validUntil");
    }

    static boolean payloadMatches(UsageContract record, ObjectNode subject) {
        boolean same = Objects.equals(text(subject, "contractNegotiationId"), record.getContractNegotiationId())
                && Objects.equals(text(subject, "assetId"), record.getAssetId())
                && Objects.equals(text(subject, "providerId"), record.getProviderId())
                && Objects.equals(text(subject, "consumerId"), record.getConsumerId());
        String expectedHash = record.isProvider() ? record.getHash() : ownOfferHash(record);
        return same && Objects.equals(text(subject, "offerHash"), expectedHash);
    }

    static boolean withinValidity(ObjectNode credential, Instant now) {
        Instant from = date(credential, "validFrom");
        Instant until = date(credential, "validUntil");
        if (from != null && !from.minus(CLOCK_SKEW).isBefore(now)) {
            return false;
        }
        return until == null || until.plus(CLOCK_SKEW).isAfter(now);
    }

    public static String issuer(JsonNode credential) {
        JsonNode issuer = credential.get("issuer");
        if (issuer == null) {
            return null;
        }
        if (issuer.isString()) {
            return issuer.stringValue();
        }
        JsonNode id = issuer.get("id");
        return id != null && id.isString() ? id.stringValue() : null;
    }

    public static String credentialId(JsonNode credential) {
        JsonNode id = credential.get("id");
        return id != null && id.isString() ? id.stringValue() : null;
    }

    public static Instant date(JsonNode credential, String field) {
        JsonNode value = credential.get(field);
        if (value == null || !value.isString()) {
            return null;
        }
        try {
            return OffsetDateTime.parse(value.stringValue()).toInstant();
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static boolean dateOrAbsent(ObjectNode credential, String field) {
        JsonNode value = credential.get(field);
        return value == null || value.isNull() || date(credential, field) != null;
    }

    private static String text(ObjectNode subject, String field) {
        JsonNode value = subject.get(field);
        return value == null ? null : value.stringValue();
    }
}

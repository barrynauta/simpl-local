package eu.simpl.contract.manager.domain;

import eu.simpl.contract.common.Times;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import tools.jackson.databind.JsonNode;

/**
 * The local checks of a received usage contract VC, in the order of D17: missing stored data, schema, payload
 * integrity, validity and the trusted issuer list. The status lookup and the signature check need neighbours and run
 * in the service, in the same order after these.
 */
public final class CredentialChecks {

    /** The credentialSubject fields both parties sign (D17, D66). */
    public static final List<String> SUBJECT_FIELDS =
            List.of("contractNegotiationId", "assetId", "providerId", "consumerId", "offerHash");

    public static final String AGREEMENT_FIELD = "contractAgreementId";

    private CredentialChecks() {}

    /**
     * Runs checks 1 to 5 (local part).
     *
     * @param record the stored usage contract
     * @param vc the received credential
     * @param now current time
     * @param skew clock skew tolerance
     * @param trustedIssuers trusted issuer DIDs
     * @param ownSubject credentialSubject of this side's own VC (Consumer side), may be null
     * @return the first failing reason, empty when all pass
     */
    public static Optional<RejectionReason> check(
            UsageContract record,
            JsonNode vc,
            Instant now,
            Duration skew,
            Set<String> trustedIssuers,
            JsonNode ownSubject) {
        boolean provider = record.side == Side.PROVIDER;
        if (missingStoredData(record, ownSubject)) {
            return Optional.of(RejectionReason.MISSING_CONTRACT_DATA);
        }
        JsonNode subject = vc.get("credentialSubject");
        if (!schemaValid(vc, subject, provider)) {
            return Optional.of(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
        }
        if (!matchesRecord(record, subject, ownSubject)) {
            return Optional.of(RejectionReason.PAYLOAD_INTEGRITY_MISMATCH);
        }
        if (!withinValidity(vc, now, skew)) {
            return Optional.of(RejectionReason.CONTRACT_VALIDITY_ISSUE);
        }
        if (!trustedIssuers.contains(issuerOf(vc))) {
            return Optional.of(trustReason(record.side));
        }
        return Optional.empty();
    }

    public static RejectionReason trustReason(Side side) {
        return side == Side.PROVIDER
                ? RejectionReason.CONSUMER_CREDENTIAL_TRUST_ISSUE
                : RejectionReason.PROVIDER_CREDENTIAL_TRUST_ISSUE;
    }

    public static RejectionReason signatureReason(Side side) {
        return side == Side.PROVIDER
                ? RejectionReason.INVALID_CONSUMER_SIGNATURE
                : RejectionReason.INVALID_PROVIDER_SIGNATURE;
    }

    static boolean missingStoredData(UsageContract record, JsonNode ownSubject) {
        if (record.assetId == null
                || record.providerId == null
                || record.consumerId == null
                || record.offerHash == null) {
            return true;
        }
        return record.side == Side.CONSUMER
                && (ownSubject == null || !textOf(ownSubject, "offerHash").isPresent());
    }

    static boolean schemaValid(JsonNode vc, JsonNode subject, boolean provider) {
        if (subject == null || !subject.isObject()) {
            return false;
        }
        for (String field : SUBJECT_FIELDS) {
            if (textOf(subject, field).isEmpty()) {
                return false;
            }
        }
        if (!provider && textOf(subject, AGREEMENT_FIELD).isEmpty()) {
            return false;
        }
        return dateOrAbsent(vc, "validFrom") && dateOrAbsent(vc, "validUntil") && issuerOf(vc) != null;
    }

    static boolean matchesRecord(UsageContract record, JsonNode subject, JsonNode ownSubject) {
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("contractNegotiationId", record.contractNegotiationId);
        expected.put("assetId", record.assetId);
        expected.put("providerId", record.providerId);
        expected.put("consumerId", record.consumerId);
        expected.put("offerHash", record.offerHash);
        for (Map.Entry<String, String> entry : expected.entrySet()) {
            if (!Objects.equals(
                    entry.getValue(), textOf(subject, entry.getKey()).orElse(null))) {
                return false;
            }
        }
        if (record.side == Side.CONSUMER) {
            if (!Objects.equals(
                    textOf(ownSubject, "offerHash").orElse(null),
                    textOf(subject, "offerHash").orElse(null))) {
                return false;
            }
            return record.contractAgreementId == null
                    || record.contractAgreementId
                            .toString()
                            .equalsIgnoreCase(textOf(subject, AGREEMENT_FIELD).orElse(""));
        }
        return true;
    }

    static boolean withinValidity(JsonNode vc, Instant now, Duration skew) {
        Optional<Instant> from = textOf(vc, "validFrom").flatMap(Times::parse);
        Optional<Instant> until = textOf(vc, "validUntil").flatMap(Times::parse);
        boolean started = from.map(f -> f.minus(skew).isBefore(now)).orElse(true);
        boolean notEnded = until.map(u -> u.plus(skew).isAfter(now)).orElse(true);
        return started && notEnded;
    }

    /**
     * The issuer DID of a credential: the string or the id of the issuer object.
     *
     * @param vc the credential
     * @return the DID or null
     */
    public static String issuerOf(JsonNode vc) {
        JsonNode issuer = vc.get("issuer");
        if (issuer == null) {
            return null;
        }
        if (issuer.isString()) {
            return issuer.asString();
        }
        return issuer.isObject() ? textOf(issuer, "id").orElse(null) : null;
    }

    /**
     * Reads a non-empty text member.
     *
     * @param node the object
     * @param field the member
     * @return the text
     */
    public static Optional<String> textOf(JsonNode node, String field) {
        if (node == null) {
            return Optional.empty();
        }
        JsonNode value = node.get(field);
        return value != null && value.isString() && !value.asString().isEmpty()
                ? Optional.of(value.asString())
                : Optional.empty();
    }

    private static boolean dateOrAbsent(JsonNode vc, String field) {
        JsonNode value = vc.get(field);
        if (value == null || value.isNull()) {
            return true;
        }
        return value.isString() && Times.parse(value.asString()).isPresent();
    }

    /**
     * The credentialSubject this side signs, built from its own record only (D17, D66).
     *
     * @param record the stored usage contract
     * @param withAgreement whether contractAgreementId is added (Provider's VC)
     * @return the subject members
     */
    public static Map<String, String> subjectOf(UsageContract record, boolean withAgreement) {
        Map<String, String> subject = new LinkedHashMap<>();
        subject.put("contractNegotiationId", record.contractNegotiationId);
        subject.put("assetId", record.assetId);
        subject.put("providerId", record.providerId);
        subject.put("consumerId", record.consumerId);
        subject.put("offerHash", record.offerHash);
        if (withAgreement && record.contractAgreementId != null) {
            subject.put(AGREEMENT_FIELD, record.contractAgreementId.toString());
        }
        subject.values().removeIf(Objects::isNull);
        return subject;
    }
}

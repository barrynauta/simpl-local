package eu.simpl.contract.manager.domain;

import eu.simpl.contract.common.outbound.DependencyException;
import eu.simpl.contract.manager.domain.Enums.Side;
import eu.simpl.contract.manager.domain.Enums.ValidationResult;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import tools.jackson.databind.JsonNode;

/**
 * The validation of a received usage contract VC (D16, D17, D38, D47), in the fixed check order: stored data, schema,
 * integrity, validity, trust, signature, and on the Provider side an existing usage contract. The first failing check
 * gives the reason. Cryptography is never checked here: the Signer Service does it (REUSE-01).
 */
public final class CredentialChecks {
    static final List<String> SUBJECT_FIELDS =
            List.of("contractNegotiationId", "assetId", "providerId", "consumerId", "offerHash");

    private CredentialChecks() {}

    /** What the checks need from the neighbours and the store. Technical failures throw DependencyException. */
    public interface Ports {
        /** Status of the credential at the VC Issuer (ACTIVE, REVOKED, SUSPENDED), or null when unknown. */
        String credentialStatus(String credentialId);

        /** Signer Service result: VALID, INVALID or INDETERMINATE. */
        String signatureResult(JsonNode credential);

        /** Another usage contract for the same Consumer and resource is active or signed by the Provider (D47). */
        boolean otherActiveOrSigned(UsageContract contract);
    }

    /** The result of one validation. */
    public record Outcome(ValidationResult result, String reason, String detail) {
        static Outcome rejected(String reason, String detail) {
            return new Outcome(ValidationResult.REJECTED, reason, detail);
        }

        static Outcome failed(String detail) {
            return new Outcome(ValidationResult.FAILED, RejectionReason.TECHNICAL, detail);
        }
    }

    public static final Outcome SUCCESS = new Outcome(ValidationResult.SUCCESS, null, null);

    public static Outcome check(
            UsageContract c,
            JsonNode vc,
            JsonNode ownCredential,
            Set<String> trusted,
            Instant now,
            long skew,
            Ports ports) {
        Outcome o = storedData(c, ownCredential);
        if (o == null) {
            o = schema(c, vc);
        }
        JsonNode subject = subject(vc);
        if (o == null) {
            o = integrity(c, subject, ownCredential);
        }
        if (o == null) {
            o = validity(c.side, vc, now, skew);
        }
        try {
            if (o == null) {
                o = remoteChecks(c, vc, trusted, ports);
            }
        } catch (DependencyException e) {
            return Outcome.failed("A service needed for the validation failed (" + e.neighbour() + ").");
        }
        return o == null ? SUCCESS : o;
    }

    /** Trust, signature and existing usage contract: the checks that call neighbours or the store. */
    private static Outcome remoteChecks(UsageContract c, JsonNode vc, Set<String> trusted, Ports ports) {
        Outcome o = trust(c.side, vc, trusted, ports);
        if (o == null) {
            o = signature(c.side, vc, ports);
        }
        if (o == null && c.side == Side.PROVIDER && ports.otherActiveOrSigned(c)) {
            o = Outcome.rejected(
                    RejectionReason.EXISTING, "Another usage contract for this Consumer and resource exists.");
        }
        return o;
    }

    static Outcome storedData(UsageContract c, JsonNode ownCredential) {
        boolean missing = blank(c.assetId) || blank(c.providerId) || blank(c.consumerId);
        if (c.side == Side.PROVIDER) {
            missing = missing || blank(c.offerHash);
        } else {
            missing = missing || ownCredential == null || text(subject(ownCredential), "offerHash") == null;
        }
        return missing
                ? Outcome.rejected(
                        RejectionReason.MISSING_CONTRACT_DATA,
                        "Stored usage contract data needed for the comparison is missing.")
                : null;
    }

    static Outcome schema(UsageContract c, JsonNode vc) {
        JsonNode subject = subject(vc);
        if (subject == null || !subject.isObject()) {
            return Outcome.rejected(RejectionReason.SCHEMA, "credentialSubject is not an object.");
        }
        for (String f : SUBJECT_FIELDS) {
            if (text(subject, f) == null) {
                return Outcome.rejected(
                        RejectionReason.SCHEMA, "credentialSubject." + f + " is missing or not a string.");
            }
        }
        if (c.side == Side.CONSUMER && text(subject, "contractAgreementId") == null) {
            return Outcome.rejected(
                    RejectionReason.SCHEMA, "credentialSubject.contractAgreementId is missing or not a string.");
        }
        return dateFormats(vc);
    }

    private static Outcome dateFormats(JsonNode vc) {
        for (String f : List.of("validFrom", "validUntil")) {
            JsonNode v = vc.get(f);
            if (v != null && !v.isNull() && parse(v) == null) {
                return Outcome.rejected(RejectionReason.SCHEMA, f + " is not an RFC 3339 date-time.");
            }
        }
        return null;
    }

    static Outcome integrity(UsageContract c, JsonNode subject, JsonNode ownCredential) {
        String[][] pairs = {
            {"contractNegotiationId", c.contractNegotiationId},
            {"assetId", c.assetId},
            {"providerId", c.providerId},
            {"consumerId", c.consumerId}
        };
        for (String[] p : pairs) {
            if (!Objects.equals(text(subject, p[0]), p[1])) {
                return Outcome.rejected(
                        RejectionReason.INTEGRITY,
                        "credentialSubject." + p[0] + " differs from the stored usage contract.");
            }
        }
        String expectedHash = c.side == Side.PROVIDER ? c.offerHash : text(subject(ownCredential), "offerHash");
        if (!Objects.equals(text(subject, "offerHash"), expectedHash)) {
            return Outcome.rejected(
                    RejectionReason.INTEGRITY, "credentialSubject.offerHash differs from the offer hash.");
        }
        if (c.side == Side.CONSUMER
                && c.contractAgreementId != null
                && !c.contractAgreementId.equalsIgnoreCase(text(subject, "contractAgreementId"))) {
            return Outcome.rejected(
                    RejectionReason.INTEGRITY,
                    "credentialSubject.contractAgreementId differs from the stored usage contract.");
        }
        return null;
    }

    static Outcome validity(Side side, JsonNode vc, Instant now, long skew) {
        Instant from = parse(vc.get("validFrom"));
        Instant until = parse(vc.get("validUntil"));
        if (from != null && !from.minusSeconds(skew).isBefore(now)) {
            return Outcome.rejected(RejectionReason.VALIDITY, "The credential is not valid yet.");
        }
        if (until != null && !until.plusSeconds(skew).isAfter(now)) {
            return Outcome.rejected(RejectionReason.VALIDITY, "The credential has expired.");
        }
        return null;
    }

    static Outcome trust(Side side, JsonNode vc, Set<String> trusted, Ports ports) {
        String issuer = issuer(vc);
        if (issuer == null || !trusted.contains(issuer)) {
            return Outcome.rejected(RejectionReason.trust(side), "The credential issuer is not trusted.");
        }
        String id = text(vc, "id");
        if (id == null) {
            return Outcome.rejected(
                    RejectionReason.trust(side), "The credential has no id, so its status cannot be checked.");
        }
        String status = ports.credentialStatus(id);
        if (!"ACTIVE".equals(status)) {
            return Outcome.rejected(RejectionReason.trust(side), "The credential status is not ACTIVE.");
        }
        return null;
    }

    static Outcome signature(Side side, JsonNode vc, Ports ports) {
        String result = ports.signatureResult(vc);
        if ("VALID".equals(result)) {
            return null;
        }
        if ("INVALID".equals(result)) {
            return Outcome.rejected(RejectionReason.signature(side), "The credential signature is not valid.");
        }
        return Outcome.failed("The Signer Service could not decide on the signature.");
    }

    public static JsonNode subject(JsonNode vc) {
        if (vc == null) {
            return null;
        }
        JsonNode s = vc.get("credentialSubject");
        if (s != null && s.isArray()) {
            return s.isEmpty() ? null : s.get(0);
        }
        return s;
    }

    public static String issuer(JsonNode vc) {
        JsonNode i = vc.get("issuer");
        if (i == null) {
            return null;
        }
        if (i.isString()) {
            return i.stringValue();
        }
        return i.isObject() ? text(i, "id") : null;
    }

    public static String text(JsonNode node, String field) {
        if (node == null || !node.isObject()) {
            return null;
        }
        JsonNode v = node.get(field);
        return v != null && v.isString() && !v.stringValue().isEmpty() ? v.stringValue() : null;
    }

    public static Instant parse(JsonNode v) {
        if (v == null || !v.isString()) {
            return null;
        }
        try {
            return OffsetDateTime.parse(v.stringValue()).toInstant();
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }
}

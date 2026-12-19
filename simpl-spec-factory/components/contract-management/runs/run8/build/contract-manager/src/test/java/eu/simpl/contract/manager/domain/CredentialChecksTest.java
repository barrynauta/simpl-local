package eu.simpl.contract.manager.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

class CredentialChecksTest {

    private static final ObjectMapper MAPPER = JsonMapper.builder().build();
    private static final Instant NOW = Instant.parse("2026-06-01T12:00:00Z");
    private static final Duration SKEW = Duration.ofSeconds(60);
    private static final String ISSUER = "did:web:issuer.test";
    private static final UUID AGREEMENT = UUID.fromString("0f4c4c1e-3b9a-4f39-8d55-6a0e9a3a7f11");

    private static UsageContract record(Side side) {
        UsageContract c = new UsageContract();
        c.side = side;
        c.contractNegotiationId = "neg-1";
        c.assetId = "asset-1";
        c.providerId = "did:web:p";
        c.consumerId = "did:web:c";
        c.offerHash = "a".repeat(64);
        c.contractAgreementId = AGREEMENT;
        return c;
    }

    private static ObjectNode vc(UsageContract c, boolean withAgreement) {
        ObjectNode vc = MAPPER.createObjectNode();
        vc.put("issuer", ISSUER);
        vc.put("validFrom", "2026-06-01T11:00:00Z");
        vc.put("validUntil", "2027-06-01T11:00:00Z");
        vc.set("credentialSubject", MAPPER.valueToTree(CredentialChecks.subjectOf(c, withAgreement)));
        return vc;
    }

    private static JsonNode own(UsageContract c) {
        return MAPPER.valueToTree(CredentialChecks.subjectOf(c, true));
    }

    private static Optional<RejectionReason> check(UsageContract c, JsonNode vc) {
        return CredentialChecks.check(c, vc, NOW, SKEW, Set.of(ISSUER), own(c));
    }

    @Test
    void validCredentialsPassOnBothSides() {
        UsageContract provider = record(Side.PROVIDER);
        assertThat(check(provider, vc(provider, false))).isEmpty();
        UsageContract consumer = record(Side.CONSUMER);
        assertThat(check(consumer, vc(consumer, true))).isEmpty();
    }

    @Test
    void missingStoredData() {
        for (String field : new String[] {"assetId", "providerId", "consumerId", "offerHash"}) {
            UsageContract c = record(Side.PROVIDER);
            ObjectNode vc = vc(c, false);
            switch (field) {
                case "assetId" -> c.assetId = null;
                case "providerId" -> c.providerId = null;
                case "consumerId" -> c.consumerId = null;
                default -> c.offerHash = null;
            }
            assertThat(check(c, vc)).contains(RejectionReason.MISSING_CONTRACT_DATA);
        }
        UsageContract consumer = record(Side.CONSUMER);
        assertThat(CredentialChecks.check(consumer, vc(consumer, true), NOW, SKEW, Set.of(ISSUER), null))
                .contains(RejectionReason.MISSING_CONTRACT_DATA);
        assertThat(CredentialChecks.check(
                        consumer, vc(consumer, true), NOW, SKEW, Set.of(ISSUER), MAPPER.createObjectNode()))
                .contains(RejectionReason.MISSING_CONTRACT_DATA);
        UsageContract provider = record(Side.PROVIDER);
        assertThat(CredentialChecks.check(provider, vc(provider, false), NOW, SKEW, Set.of(ISSUER), null))
                .isEmpty();
    }

    @Test
    void schemaProblems() {
        UsageContract c = record(Side.PROVIDER);
        ObjectNode noSubject = vc(c, false);
        noSubject.remove("credentialSubject");
        assertThat(check(c, noSubject)).contains(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
        ObjectNode textSubject = vc(c, false);
        textSubject.put("credentialSubject", "x");
        assertThat(check(c, textSubject)).contains(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
        for (String field : CredentialChecks.SUBJECT_FIELDS) {
            ObjectNode vc = vc(c, false);
            ((ObjectNode) vc.get("credentialSubject")).remove(field);
            assertThat(check(c, vc)).as(field).contains(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
        }
        ObjectNode badDate = vc(c, false);
        badDate.put("validFrom", "yesterday");
        assertThat(check(c, badDate)).contains(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
        ObjectNode numberDate = vc(c, false);
        numberDate.put("validUntil", 5);
        assertThat(check(c, numberDate)).contains(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
        ObjectNode noIssuer = vc(c, false);
        noIssuer.remove("issuer");
        assertThat(check(c, noIssuer)).contains(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
        UsageContract consumer = record(Side.CONSUMER);
        assertThat(check(consumer, vc(consumer, false))).contains(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
    }

    @Test
    void absentAndNullDatesAreAccepted() {
        UsageContract c = record(Side.PROVIDER);
        ObjectNode vc = vc(c, false);
        vc.remove("validFrom");
        vc.putNull("validUntil");
        assertThat(check(c, vc)).isEmpty();
    }

    @Test
    void integrityMismatch() {
        for (String field : CredentialChecks.SUBJECT_FIELDS) {
            UsageContract c = record(Side.PROVIDER);
            ObjectNode vc = vc(c, false);
            ((ObjectNode) vc.get("credentialSubject")).put(field, "other");
            assertThat(check(c, vc)).as(field).contains(RejectionReason.PAYLOAD_INTEGRITY_MISMATCH);
        }
        UsageContract consumer = record(Side.CONSUMER);
        ObjectNode otherAgreement = vc(consumer, true);
        ((ObjectNode) otherAgreement.get("credentialSubject"))
                .put("contractAgreementId", UUID.randomUUID().toString());
        assertThat(check(consumer, otherAgreement)).contains(RejectionReason.PAYLOAD_INTEGRITY_MISMATCH);
        ObjectNode upper = vc(consumer, true);
        ((ObjectNode) upper.get("credentialSubject"))
                .put("contractAgreementId", AGREEMENT.toString().toUpperCase());
        assertThat(check(consumer, upper)).isEmpty();
        UsageContract noAgreement = record(Side.CONSUMER);
        ObjectNode anyAgreement = vc(noAgreement, true);
        noAgreement.contractAgreementId = null;
        assertThat(CredentialChecks.check(
                        noAgreement, anyAgreement, NOW, SKEW, Set.of(ISSUER), own(record(Side.CONSUMER))))
                .isEmpty();
        UsageContract ownDiffers = record(Side.CONSUMER);
        ObjectNode ownSubject = (ObjectNode) own(ownDiffers);
        ownSubject.put("offerHash", "b".repeat(64));
        assertThat(CredentialChecks.check(ownDiffers, vc(ownDiffers, true), NOW, SKEW, Set.of(ISSUER), ownSubject))
                .contains(RejectionReason.PAYLOAD_INTEGRITY_MISMATCH);
    }

    @Test
    void validityWindowWithSkew() {
        UsageContract c = record(Side.PROVIDER);
        ObjectNode future = vc(c, false);
        future.put("validFrom", "2026-06-01T12:00:59Z");
        assertThat(check(c, future)).isEmpty();
        future.put("validFrom", "2026-06-01T12:01:00Z");
        assertThat(check(c, future)).contains(RejectionReason.CONTRACT_VALIDITY_ISSUE);
        ObjectNode past = vc(c, false);
        past.put("validUntil", "2026-06-01T11:59:01Z");
        assertThat(check(c, past)).isEmpty();
        past.put("validUntil", "2026-06-01T11:59:00Z");
        assertThat(check(c, past)).contains(RejectionReason.CONTRACT_VALIDITY_ISSUE);
    }

    @Test
    void untrustedIssuerGivesTheSideSpecificReason() {
        UsageContract provider = record(Side.PROVIDER);
        assertThat(CredentialChecks.check(provider, vc(provider, false), NOW, SKEW, Set.of("did:web:x"), own(provider)))
                .contains(RejectionReason.CONSUMER_CREDENTIAL_TRUST_ISSUE);
        UsageContract consumer = record(Side.CONSUMER);
        assertThat(CredentialChecks.check(consumer, vc(consumer, true), NOW, SKEW, Set.of(), own(consumer)))
                .contains(RejectionReason.PROVIDER_CREDENTIAL_TRUST_ISSUE);
        assertThat(CredentialChecks.signatureReason(Side.PROVIDER))
                .isEqualTo(RejectionReason.INVALID_CONSUMER_SIGNATURE);
        assertThat(CredentialChecks.signatureReason(Side.CONSUMER))
                .isEqualTo(RejectionReason.INVALID_PROVIDER_SIGNATURE);
    }

    @Test
    void issuerForms() {
        ObjectNode vc = MAPPER.createObjectNode();
        assertThat(CredentialChecks.issuerOf(vc)).isNull();
        vc.put("issuer", "did:web:a");
        assertThat(CredentialChecks.issuerOf(vc)).isEqualTo("did:web:a");
        vc.set("issuer", MAPPER.createObjectNode().put("id", "did:web:b"));
        assertThat(CredentialChecks.issuerOf(vc)).isEqualTo("did:web:b");
        vc.set("issuer", MAPPER.createObjectNode());
        assertThat(CredentialChecks.issuerOf(vc)).isNull();
        vc.put("issuer", 7);
        assertThat(CredentialChecks.issuerOf(vc)).isNull();
    }

    @Test
    void textOfIgnoresEmptyAndNonText() {
        ObjectNode node = MAPPER.createObjectNode().put("a", "").put("b", 1).put("c", "x");
        assertThat(CredentialChecks.textOf(null, "a")).isEmpty();
        assertThat(CredentialChecks.textOf(node, "a")).isEmpty();
        assertThat(CredentialChecks.textOf(node, "b")).isEmpty();
        assertThat(CredentialChecks.textOf(node, "z")).isEmpty();
        assertThat(CredentialChecks.textOf(node, "c")).contains("x");
    }

    @Test
    void subjectLeavesOutMissingValues() {
        UsageContract c = record(Side.PROVIDER);
        c.assetId = null;
        assertThat(CredentialChecks.subjectOf(c, true))
                .doesNotContainKey("assetId")
                .containsKey("contractAgreementId");
        assertThat(CredentialChecks.subjectOf(c, false)).doesNotContainKey("contractAgreementId");
        c.contractAgreementId = null;
        assertThat(CredentialChecks.subjectOf(c, true)).doesNotContainKey("contractAgreementId");
    }
}

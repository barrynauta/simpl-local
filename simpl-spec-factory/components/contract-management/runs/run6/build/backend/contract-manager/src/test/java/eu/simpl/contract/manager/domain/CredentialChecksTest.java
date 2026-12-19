package eu.simpl.contract.manager.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** The local checks of D17 in their order. */
class CredentialChecksTest {

    static final JsonMapper JSON = JsonMapper.builder().build();
    static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");
    static final Set<String> TRUSTED = Set.of("did:web:issuer.test");
    static final String HASH = "a".repeat(64);

    UsageContract provider() {
        UsageContract c = UsageContract.initiated("n-1", "did:web:c", "a-1", "did:web:p", NOW);
        c.setHash(HASH);
        return c;
    }

    ObjectNode vc() {
        ObjectNode vc = JSON.createObjectNode();
        vc.put("id", "urn:uuid:1");
        vc.put("issuer", "did:web:issuer.test");
        vc.put("validFrom", "2026-11-01T00:00:00Z");
        vc.put("validUntil", "2027-11-01T00:00:00Z");
        vc.putObject("credentialSubject")
                .put("contractNegotiationId", "n-1")
                .put("assetId", "a-1")
                .put("providerId", "did:web:p")
                .put("consumerId", "did:web:c")
                .put("offerHash", HASH);
        return vc;
    }

    ObjectNode subject(ObjectNode vc) {
        return (ObjectNode) vc.get("credentialSubject");
    }

    @Test
    void aMatchingCredentialPasses() {
        assertThat(CredentialChecks.check(provider(), vc(), NOW, TRUSTED)).isEmpty();
        ObjectNode array = vc();
        array.putArray("credentialSubject").add(subject(vc()));
        assertThat(CredentialChecks.check(provider(), array, NOW, TRUSTED)).isEmpty();
        ObjectNode issuerObject = vc();
        issuerObject.putObject("issuer").put("id", "did:web:issuer.test");
        assertThat(CredentialChecks.check(provider(), issuerObject, NOW, TRUSTED))
                .isEmpty();
        ObjectNode open = vc();
        open.remove("validFrom");
        open.remove("validUntil");
        assertThat(CredentialChecks.check(provider(), open, NOW, TRUSTED)).isEmpty();
    }

    @Test
    void missingStoredDataComesFirst() {
        UsageContract c = provider();
        c.setHash(null);
        ObjectNode broken = JSON.createObjectNode();
        assertThat(CredentialChecks.check(c, broken, NOW, TRUSTED)).contains(RejectionReason.MISSING_CONTRACT_DATA);
        for (String field : new String[] {"asset", "provider", "consumer"}) {
            UsageContract m = provider();
            switch (field) {
                case "asset" -> m.setAssetId(null);
                case "provider" -> m.setProviderId(null);
                default -> m.setConsumerId(null);
            }
            assertThat(CredentialChecks.check(m, vc(), NOW, TRUSTED)).contains(RejectionReason.MISSING_CONTRACT_DATA);
        }
    }

    @Test
    void schemaProblems() {
        for (String field : CredentialChecks.SUBJECT_FIELDS) {
            ObjectNode missing = vc();
            subject(missing).remove(field);
            assertThat(CredentialChecks.check(provider(), missing, NOW, TRUSTED))
                    .contains(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
            ObjectNode number = vc();
            subject(number).put(field, 5);
            assertThat(CredentialChecks.check(provider(), number, NOW, TRUSTED))
                    .contains(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
            ObjectNode blank = vc();
            subject(blank).put(field, " ");
            assertThat(CredentialChecks.check(provider(), blank, NOW, TRUSTED))
                    .contains(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
        }
        ObjectNode agreement = vc();
        subject(agreement).put("contractAgreementId", 1);
        assertThat(CredentialChecks.check(provider(), agreement, NOW, TRUSTED))
                .contains(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
        ObjectNode date = vc();
        date.put("validUntil", "tomorrow");
        assertThat(CredentialChecks.check(provider(), date, NOW, TRUSTED))
                .contains(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
        ObjectNode noSubject = vc();
        noSubject.remove("credentialSubject");
        assertThat(CredentialChecks.check(provider(), noSubject, NOW, TRUSTED))
                .contains(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
        ObjectNode twoSubjects = vc();
        twoSubjects.putArray("credentialSubject").add(subject(vc())).add(subject(vc()));
        assertThat(CredentialChecks.check(provider(), twoSubjects, NOW, TRUSTED))
                .contains(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
    }

    @Test
    void payloadMismatches() {
        for (String field : CredentialChecks.SUBJECT_FIELDS) {
            ObjectNode other = vc();
            subject(other).put(field, "different");
            assertThat(CredentialChecks.check(provider(), other, NOW, TRUSTED))
                    .contains(RejectionReason.PAYLOAD_INTEGRITY_MISMATCH);
        }
    }

    @Test
    void validityWithClockSkew() {
        ObjectNode future = vc();
        future.put("validFrom", NOW.plusSeconds(61).toString());
        assertThat(CredentialChecks.check(provider(), future, NOW, TRUSTED))
                .contains(RejectionReason.CONTRACT_VALIDITY_ISSUE);
        ObjectNode nearFuture = vc();
        nearFuture.put("validFrom", NOW.plusSeconds(59).toString());
        assertThat(CredentialChecks.check(provider(), nearFuture, NOW, TRUSTED)).isEmpty();
        ObjectNode expired = vc();
        expired.put("validUntil", NOW.minusSeconds(61).toString());
        assertThat(CredentialChecks.check(provider(), expired, NOW, TRUSTED))
                .contains(RejectionReason.CONTRACT_VALIDITY_ISSUE);
        ObjectNode justExpired = vc();
        justExpired.put("validUntil", NOW.minusSeconds(59).toString());
        assertThat(CredentialChecks.check(provider(), justExpired, NOW, TRUSTED))
                .isEmpty();
    }

    @Test
    void untrustedIssuer() {
        ObjectNode other = vc();
        other.put("issuer", "did:web:other.test");
        assertThat(CredentialChecks.check(provider(), other, NOW, TRUSTED))
                .contains(RejectionReason.CONSUMER_CREDENTIAL_TRUST_ISSUE);
        ObjectNode none = vc();
        none.remove("issuer");
        assertThat(CredentialChecks.check(provider(), none, NOW, TRUSTED))
                .contains(RejectionReason.CONSUMER_CREDENTIAL_TRUST_ISSUE);
        ObjectNode badObject = vc();
        badObject.putObject("issuer").put("id", 3);
        assertThat(CredentialChecks.issuer(badObject)).isNull();
    }

    @Test
    void consumerSideComparesWithItsOwnOffer() {
        UsageContract c = UsageContract.offerReceived("n-1", "<p>x</p>", HASH, NOW);
        c.setAssetId("a-1");
        c.setProviderId("did:web:p");
        c.setConsumerId("did:web:c");
        assertThat(CredentialChecks.check(c, vc(), NOW, TRUSTED)).contains(RejectionReason.MISSING_CONTRACT_DATA);
        c.setConsumerCredential(JSON.writeValueAsString(vc()));
        assertThat(CredentialChecks.check(c, vc(), NOW, TRUSTED)).isEmpty();
        ObjectNode untrusted = vc();
        untrusted.put("issuer", "did:web:x");
        assertThat(CredentialChecks.check(c, untrusted, NOW, TRUSTED))
                .contains(RejectionReason.PROVIDER_CREDENTIAL_TRUST_ISSUE);
    }

    @Test
    void helpers() {
        assertThat(CredentialChecks.credentialId(vc())).isEqualTo("urn:uuid:1");
        ObjectNode noId = vc();
        noId.put("id", 7);
        assertThat(CredentialChecks.credentialId(noId)).isNull();
        assertThat(CredentialChecks.date(vc(), "validFrom")).isEqualTo(Instant.parse("2026-11-01T00:00:00Z"));
        assertThat(CredentialChecks.date(vc(), "missing")).isNull();
        assertThat(Vc.subjectField(JSON.writeValueAsString(vc()), "assetId")).isEqualTo("a-1");
        assertThat(Vc.subjectField("not json", "assetId")).isNull();
        assertThat(Vc.parse("[1]")).isNull();
    }
}

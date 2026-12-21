package eu.simpl.contract.manager.domain;

import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.contract.common.outbound.DependencyException;
import eu.simpl.contract.manager.domain.Enums.EstablishmentStatus;
import eu.simpl.contract.manager.domain.Enums.LifecycleAction;
import eu.simpl.contract.manager.domain.Enums.LifecycleStatus;
import eu.simpl.contract.manager.domain.Enums.OfferStatus;
import eu.simpl.contract.manager.domain.Enums.ProcessStatus;
import eu.simpl.contract.manager.domain.Enums.Side;
import eu.simpl.contract.manager.domain.Enums.ValidationResult;
import eu.simpl.contract.manager.domain.LifecycleRules.State;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** State machine (D5, D7, D21, D22) and check order (D16, D17, D47). */
class DomainTest {
    static final JsonMapper M = new JsonMapper();
    static final Instant NOW = Instant.parse("2026-06-01T12:00:00Z");
    static final Set<String> TRUSTED = Set.of("did:web:issuer.test");

    static State st(String l, String p) {
        return new State(LifecycleStatus.valueOf(l), ProcessStatus.valueOf(p));
    }

    @ParameterizedTest
    @CsvSource({
        "PROVIDER,ACTIVE,NONE,REQUEST_REVOCATION,ACTIVE,REVOCATION_REQUESTED",
        "CONSUMER,ACTIVE,NONE,REQUEST_REVOCATION,ACTIVE,REVOCATION_REQUESTED",
        "CONSUMER,ACTIVE,REVOCATION_PENDING,ACCEPT_REVOCATION,REVOKED,NONE",
        "PROVIDER,ACTIVE,REVOCATION_PENDING,REJECT_REVOCATION,ACTIVE,NONE",
        "PROVIDER,ACTIVE,NONE,SUSPEND,SUSPENDED,NONE",
        "CONSUMER,SUSPENDED,NONE,REQUEST_REACTIVATION,SUSPENDED,REACTIVATION_REQUESTED",
        "PROVIDER,SUSPENDED,NONE,REACTIVATE,ACTIVE,NONE",
        "PROVIDER,SUSPENDED,REACTIVATION_PENDING,REACTIVATE,ACTIVE,NONE",
        "PROVIDER,ACTIVE,NONE,TERMINATE,TERMINATED,NONE",
        "PROVIDER,SUSPENDED,REACTIVATION_PENDING,TERMINATE,TERMINATED,NONE",
    })
    void actingTransitions(Side side, String l, String p, LifecycleAction a, String tl, String tp) {
        assertThat(LifecycleRules.acting(side, st(l, p), a)).contains(st(tl, tp));
    }

    @ParameterizedTest
    @CsvSource({
        "CONSUMER,ACTIVE,NONE,SUSPEND",
        "CONSUMER,SUSPENDED,NONE,REACTIVATE",
        "CONSUMER,ACTIVE,NONE,TERMINATE",
        "PROVIDER,SUSPENDED,NONE,REQUEST_REACTIVATION",
        "PROVIDER,ACTIVE,REVOCATION_REQUESTED,REQUEST_REVOCATION",
        "PROVIDER,ACTIVE,REVOCATION_REQUESTED,ACCEPT_REVOCATION",
        "PROVIDER,ACTIVE,NONE,REJECT_REVOCATION",
        "PROVIDER,SUSPENDED,NONE,SUSPEND",
        "CONSUMER,ACTIVE,NONE,REQUEST_REACTIVATION",
        "CONSUMER,SUSPENDED,REACTIVATION_REQUESTED,REQUEST_REACTIVATION",
        "PROVIDER,SUSPENDED,REACTIVATION_REQUESTED,REACTIVATE",
        "PROVIDER,TERMINATED,NONE,TERMINATE",
        "PROVIDER,PENDING,NONE,TERMINATE",
        "PROVIDER,REVOKED,NONE,REQUEST_REVOCATION",
    })
    void actingRefusals(Side side, String l, String p, LifecycleAction a) {
        assertThat(LifecycleRules.acting(side, st(l, p), a)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
        "ACTIVE,NONE,REQUEST_REVOCATION,ACTIVE,REVOCATION_PENDING",
        "ACTIVE,REVOCATION_REQUESTED,ACCEPT_REVOCATION,REVOKED,NONE",
        "ACTIVE,REVOCATION_REQUESTED,REJECT_REVOCATION,ACTIVE,NONE",
        "ACTIVE,NONE,SUSPEND,SUSPENDED,NONE",
        "SUSPENDED,NONE,REQUEST_REACTIVATION,SUSPENDED,REACTIVATION_PENDING",
        "SUSPENDED,NONE,REACTIVATE,ACTIVE,NONE",
        "SUSPENDED,REACTIVATION_REQUESTED,REACTIVATE,ACTIVE,NONE",
        "ACTIVE,NONE,TERMINATE,TERMINATED,NONE",
        "SUSPENDED,NONE,TERMINATE,TERMINATED,NONE",
    })
    void receivingTransitions(String l, String p, LifecycleAction a, String tl, String tp) {
        assertThat(LifecycleRules.receiving(st(l, p), a)).contains(st(tl, tp));
    }

    @ParameterizedTest
    @CsvSource({
        "ACTIVE,REVOCATION_PENDING,REQUEST_REVOCATION",
        "ACTIVE,REVOCATION_PENDING,ACCEPT_REVOCATION",
        "ACTIVE,NONE,REJECT_REVOCATION",
        "SUSPENDED,NONE,SUSPEND",
        "ACTIVE,NONE,REQUEST_REACTIVATION",
        "SUSPENDED,REACTIVATION_PENDING,REACTIVATE",
        "ACTIVE,NONE,REACTIVATE",
        "TERMINATED,NONE,TERMINATE",
        "REVOKED,NONE,SUSPEND",
    })
    void receivingRefusals(String l, String p, LifecycleAction a) {
        assertThat(LifecycleRules.receiving(st(l, p), a)).isEmpty();
    }

    @Test
    void actorsAndReasons() {
        assertThat(LifecycleRules.actor(LifecycleAction.SUSPEND)).isEqualTo(Side.PROVIDER);
        assertThat(LifecycleRules.actor(LifecycleAction.REACTIVATE)).isEqualTo(Side.PROVIDER);
        assertThat(LifecycleRules.actor(LifecycleAction.TERMINATE)).isEqualTo(Side.PROVIDER);
        assertThat(LifecycleRules.actor(LifecycleAction.REQUEST_REACTIVATION)).isEqualTo(Side.CONSUMER);
        assertThat(LifecycleRules.actor(LifecycleAction.REQUEST_REVOCATION)).isNull();
        assertThat(LifecycleRules.mayTake(Side.CONSUMER, LifecycleAction.ACCEPT_REVOCATION))
                .isTrue();
        assertThat(LifecycleRules.mayTake(Side.CONSUMER, LifecycleAction.SUSPEND))
                .isFalse();
        assertThat(LifecycleAction.SUSPEND.reasonRequired()).isTrue();
        assertThat(LifecycleAction.REQUEST_REVOCATION.reasonRequired()).isTrue();
        assertThat(LifecycleAction.ACCEPT_REVOCATION.reasonRequired()).isFalse();
        assertThat(LifecycleAction.REACTIVATE.reasonRequired()).isFalse();
        assertThat(Side.PROVIDER.other()).isEqualTo(Side.CONSUMER);
        assertThat(Side.CONSUMER.other()).isEqualTo(Side.PROVIDER);
        assertThat(OfferStatus.ACCEPTED.wire()).isEqualTo("APPROVED");
        assertThat(OfferStatus.REJECTED.wire()).isEqualTo("REJECTED");
        assertThat(EstablishmentStatus.FINALIZED.isFinal()).isTrue();
        assertThat(EstablishmentStatus.TERMINATED.isFinal()).isTrue();
        assertThat(EstablishmentStatus.FINALIZING.isFinal()).isFalse();
        assertThat(RejectionReason.trust(Side.PROVIDER)).isEqualTo("CONSUMER_CREDENTIAL_TRUST_ISSUE");
        assertThat(RejectionReason.trust(Side.CONSUMER)).isEqualTo("PROVIDER_CREDENTIAL_TRUST_ISSUE");
        assertThat(RejectionReason.signature(Side.PROVIDER)).isEqualTo("INVALID_CONSUMER_SIGNATURE");
        assertThat(RejectionReason.signature(Side.CONSUMER)).isEqualTo("INVALID_PROVIDER_SIGNATURE");
    }

    @Test
    void usageContractStates() {
        UsageContract c = new UsageContract();
        c.processStatus = ProcessStatus.ACCEPTED;
        c.establishment(EstablishmentStatus.CREATED);
        assertThat(c.lifecycleStatus).isEqualTo(LifecycleStatus.PENDING);
        assertThat(c.processStatus).isEqualTo(ProcessStatus.ACCEPTED);
        assertThat(c.isActive()).isFalse();
        c.establishment(EstablishmentStatus.FINALIZED);
        assertThat(c.lifecycleStatus).isEqualTo(LifecycleStatus.ACTIVE);
        assertThat(c.processStatus).isEqualTo(ProcessStatus.NONE);
        assertThat(c.isActive()).isTrue();
        c.lifecycleStatus = LifecycleStatus.SUSPENDED;
        assertThat(c.isActive()).isTrue();
        c.lifecycleStatus = LifecycleStatus.REVOKED;
        assertThat(c.isActive()).isFalse();
        c.processStatus = ProcessStatus.REVOCATION_PENDING;
        c.establishment(EstablishmentStatus.TERMINATED);
        assertThat(c.lifecycleStatus).isEqualTo(LifecycleStatus.TERMINATED);
        assertThat(c.processStatus).isEqualTo(ProcessStatus.NONE);
        assertThat(c.isActive()).isFalse();
        assertThat(c.decisionRunning(NOW, 60)).isFalse();
        c.decisionStartedAt = NOW.minusSeconds(59);
        assertThat(c.decisionRunning(NOW, 60)).isTrue();
        c.decisionStartedAt = NOW.minusSeconds(60);
        assertThat(c.decisionRunning(NOW, 60)).isFalse();
    }

    @Test
    void availableActions() {
        UsageContract c = new UsageContract();
        c.side = Side.CONSUMER;
        c.offerStatus = OfferStatus.CREATED;
        c.establishment(EstablishmentStatus.CREATED);
        assertThat(AvailableActions.of(c, false, true)).isEmpty();
        assertThat(AvailableActions.of(c, true, true)).containsExactly("ACCEPT_OFFER", "REJECT_OFFER");
        c.offerStatus = OfferStatus.ACCEPTED;
        assertThat(AvailableActions.of(c, true, false)).isEmpty();
        c.establishment(EstablishmentStatus.FINALIZED);
        assertThat(AvailableActions.of(c, true, false)).containsExactly("REQUEST_REVOCATION");
        c.side = Side.PROVIDER;
        assertThat(AvailableActions.of(c, true, true))
                .containsExactly("REQUEST_REVOCATION", "SUSPEND", "TERMINATE", "UPDATE_CONSENT");
        assertThat(AvailableActions.of(c, true, false)).doesNotContain("UPDATE_CONSENT");
        c.side = Side.CONSUMER;
        assertThat(AvailableActions.of(c, true, true)).doesNotContain("UPDATE_CONSENT");
    }

    // ---- check order ----

    static UsageContract provider() {
        UsageContract c = new UsageContract();
        c.side = Side.PROVIDER;
        c.contractNegotiationId = "n1";
        c.contractAgreementId = "ca1";
        c.assetId = "a1";
        c.providerId = "p1";
        c.consumerId = "c1";
        c.offerHash = "h1";
        return c;
    }

    static ObjectNode vc(String hash) {
        ObjectNode vc = M.createObjectNode();
        vc.put("id", "urn:uuid:1");
        vc.put("issuer", "did:web:issuer.test");
        vc.put("validFrom", "2026-05-01T00:00:00Z");
        vc.put("validUntil", "2027-05-01T00:00:00Z");
        ObjectNode s = vc.putObject("credentialSubject");
        s.put("contractNegotiationId", "n1");
        s.put("assetId", "a1");
        s.put("providerId", "p1");
        s.put("consumerId", "c1");
        s.put("offerHash", hash);
        s.put("contractAgreementId", "CA1");
        return vc;
    }

    record Ports(String status, String signature, boolean existing, boolean boom) implements CredentialChecks.Ports {
        public String credentialStatus(String id) {
            if (boom) {
                throw new DependencyException("vc-issuer", DependencyException.Kind.TIMEOUT, 0);
            }
            return status;
        }

        public String signatureResult(tools.jackson.databind.JsonNode credential) {
            return signature;
        }

        public boolean otherActiveOrSigned(UsageContract contract) {
            return existing;
        }
    }

    static final Ports OK = new Ports("ACTIVE", "VALID", false, false);

    static String reason(UsageContract c, ObjectNode vc, ObjectNode own, CredentialChecks.Ports p) {
        return CredentialChecks.check(c, vc, own, TRUSTED, NOW, 60, p).reason();
    }

    @Test
    void successAndCheckOrder() {
        assertThat(CredentialChecks.check(provider(), vc("h1"), null, TRUSTED, NOW, 60, OK))
                .isEqualTo(CredentialChecks.SUCCESS);
        UsageContract missing = provider();
        missing.offerHash = null;
        // stored data comes before schema
        ObjectNode broken = vc("h1");
        broken.remove("credentialSubject");
        assertThat(reason(missing, broken, null, OK)).isEqualTo("MISSING_CONTRACT_DATA");
        assertThat(reason(provider(), broken, null, OK)).isEqualTo("SCHEMA_OR_CONTENT_VALIDATION_FAILURE");
        // schema before integrity
        ObjectNode noAsset = vc("other");
        ((ObjectNode) noAsset.get("credentialSubject")).remove("assetId");
        assertThat(reason(provider(), noAsset, null, OK)).isEqualTo("SCHEMA_OR_CONTENT_VALIDATION_FAILURE");
        ObjectNode badDate = vc("h1").put("validFrom", "yesterday");
        assertThat(reason(provider(), badDate, null, OK)).isEqualTo("SCHEMA_OR_CONTENT_VALIDATION_FAILURE");
        // integrity before validity
        ObjectNode both = vc("h2").put("validUntil", "2020-01-01T00:00:00Z");
        assertThat(reason(provider(), both, null, OK)).isEqualTo("PAYLOAD_INTEGRITY_MISMATCH");
        for (String f : new String[] {"contractNegotiationId", "assetId", "providerId", "consumerId"}) {
            ObjectNode v = vc("h1");
            ((ObjectNode) v.get("credentialSubject")).put(f, "x");
            assertThat(reason(provider(), v, null, OK)).as(f).isEqualTo("PAYLOAD_INTEGRITY_MISMATCH");
        }
        // validity before trust
        ObjectNode expiredUntrusted =
                vc("h1").put("validUntil", "2020-01-01T00:00:00Z").put("issuer", "did:web:x");
        assertThat(reason(provider(), expiredUntrusted, null, OK)).isEqualTo("CONTRACT_VALIDITY_ISSUE");
        assertThat(reason(provider(), vc("h1").put("validFrom", "2026-06-01T12:02:00Z"), null, OK))
                .isEqualTo("CONTRACT_VALIDITY_ISSUE");
        assertThat(reason(provider(), vc("h1").put("validFrom", "2026-06-01T12:00:30Z"), null, OK))
                .isNull();
        assertThat(reason(provider(), vc("h1").put("validUntil", "2026-06-01T11:59:30Z"), null, OK))
                .isNull();
        assertThat(reason(provider(), vc("h1").put("validUntil", "2026-06-01T11:58:00Z"), null, OK))
                .isEqualTo("CONTRACT_VALIDITY_ISSUE");
        // trust before signature
        Ports invalid = new Ports("ACTIVE", "INVALID", true, false);
        assertThat(reason(provider(), vc("h1").put("issuer", "did:web:x"), null, invalid))
                .isEqualTo("CONSUMER_CREDENTIAL_TRUST_ISSUE");
        ObjectNode objIssuer = vc("h1");
        objIssuer.putObject("issuer").put("id", "did:web:issuer.test");
        assertThat(reason(provider(), objIssuer, null, OK)).isNull();
        ObjectNode noId = vc("h1");
        noId.remove("id");
        assertThat(reason(provider(), noId, null, OK)).isEqualTo("CONSUMER_CREDENTIAL_TRUST_ISSUE");
        assertThat(reason(provider(), vc("h1"), null, new Ports("REVOKED", "VALID", false, false)))
                .isEqualTo("CONSUMER_CREDENTIAL_TRUST_ISSUE");
        // signature before existing
        assertThat(reason(provider(), vc("h1"), null, invalid)).isEqualTo("INVALID_CONSUMER_SIGNATURE");
        assertThat(reason(provider(), vc("h1"), null, new Ports("ACTIVE", "VALID", true, false)))
                .isEqualTo("EXISTING_USAGE_CONTRACT");
        CredentialChecks.Outcome indeterminate = CredentialChecks.check(
                provider(), vc("h1"), null, TRUSTED, NOW, 60, new Ports("ACTIVE", "INDETERMINATE", false, false));
        assertThat(indeterminate.result()).isEqualTo(ValidationResult.FAILED);
        assertThat(indeterminate.reason()).isEqualTo("TECHNICAL_VALIDATION_ERROR");
        CredentialChecks.Outcome boom = CredentialChecks.check(
                provider(), vc("h1"), null, TRUSTED, NOW, 60, new Ports("ACTIVE", "VALID", false, true));
        assertThat(boom.result()).isEqualTo(ValidationResult.FAILED);
        assertThat(boom.detail()).contains("vc-issuer");
    }

    @Test
    void consumerSideChecks() {
        UsageContract c = provider();
        c.side = Side.CONSUMER;
        c.offerHash = null;
        ObjectNode own = vc("h1");
        assertThat(reason(c, vc("h1"), own, OK)).isNull();
        assertThat(reason(c, vc("h1"), null, OK)).isEqualTo("MISSING_CONTRACT_DATA");
        assertThat(reason(c, vc("h2"), own, OK)).isEqualTo("PAYLOAD_INTEGRITY_MISMATCH");
        ObjectNode noCa = vc("h1");
        ((ObjectNode) noCa.get("credentialSubject")).remove("contractAgreementId");
        assertThat(reason(c, noCa, own, OK)).isEqualTo("SCHEMA_OR_CONTENT_VALIDATION_FAILURE");
        ObjectNode otherCa = vc("h1");
        ((ObjectNode) otherCa.get("credentialSubject")).put("contractAgreementId", "zz");
        assertThat(reason(c, otherCa, own, OK)).isEqualTo("PAYLOAD_INTEGRITY_MISMATCH");
        assertThat(reason(c, vc("h1"), own, new Ports("ACTIVE", "INVALID", true, false)))
                .isEqualTo("INVALID_PROVIDER_SIGNATURE");
        assertThat(reason(c, vc("h1"), own, new Ports("ACTIVE", "VALID", true, false)))
                .isNull();
        assertThat(reason(c, vc("h1").put("issuer", "did:web:y"), own, OK))
                .isEqualTo("PROVIDER_CREDENTIAL_TRUST_ISSUE");
        ObjectNode arraySubject = vc("h1");
        arraySubject.putArray("credentialSubject").add(vc("h1").get("credentialSubject"));
        assertThat(reason(c, arraySubject, own, OK)).isNull();
        assertThat(CredentialChecks.subject(null)).isNull();
        assertThat(CredentialChecks.subject(M.createObjectNode().set("credentialSubject", M.createArrayNode())))
                .isNull();
        assertThat(CredentialChecks.issuer(M.createObjectNode())).isNull();
        assertThat(CredentialChecks.issuer(M.createObjectNode().put("issuer", 5)))
                .isNull();
        assertThat(Optional.ofNullable(CredentialChecks.text(M.createArrayNode(), "x")))
                .isEmpty();
    }
}

package eu.simpl.contract.manager.domain;

import static eu.simpl.contract.manager.domain.LifecycleAction.ACCEPT_REVOCATION;
import static eu.simpl.contract.manager.domain.LifecycleAction.REACTIVATE;
import static eu.simpl.contract.manager.domain.LifecycleAction.REJECT_REVOCATION;
import static eu.simpl.contract.manager.domain.LifecycleAction.REQUEST_REACTIVATION;
import static eu.simpl.contract.manager.domain.LifecycleAction.REQUEST_REVOCATION;
import static eu.simpl.contract.manager.domain.LifecycleAction.SUSPEND;
import static eu.simpl.contract.manager.domain.LifecycleAction.TERMINATE;
import static eu.simpl.contract.manager.domain.LifecycleStatus.ACTIVE;
import static eu.simpl.contract.manager.domain.LifecycleStatus.PENDING;
import static eu.simpl.contract.manager.domain.LifecycleStatus.REVOKED;
import static eu.simpl.contract.manager.domain.LifecycleStatus.SUSPENDED;
import static eu.simpl.contract.manager.domain.LifecycleStatus.TERMINATED;
import static eu.simpl.contract.manager.domain.ProcessStatus.NONE;
import static eu.simpl.contract.manager.domain.ProcessStatus.REACTIVATION_PENDING;
import static eu.simpl.contract.manager.domain.ProcessStatus.REACTIVATION_REQUESTED;
import static eu.simpl.contract.manager.domain.ProcessStatus.REVOCATION_PENDING;
import static eu.simpl.contract.manager.domain.ProcessStatus.REVOCATION_REQUESTED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

class DomainTest {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();
    private static final Instant NOW = Instant.parse("2026-12-20T12:00:00Z");

    private static LifecycleState s(LifecycleStatus l, ProcessStatus p) {
        return new LifecycleState(l, p);
    }

    private static Optional<LifecycleState> act(Side side, LifecycleAction a, LifecycleStatus l, ProcessStatus p) {
        return LifecycleRules.act(side, a, s(l, p));
    }

    private static Optional<LifecycleState> receive(Side side, LifecycleAction a, LifecycleStatus l, ProcessStatus p) {
        return LifecycleRules.receive(side, a, s(l, p));
    }

    @Test
    void whoMayTakeWhichAction() {
        for (LifecycleAction a : List.of(SUSPEND, REACTIVATE, TERMINATE)) {
            assertThat(LifecycleRules.mayTake(Side.PROVIDER, a)).isTrue();
            assertThat(LifecycleRules.mayTake(Side.CONSUMER, a)).isFalse();
        }
        assertThat(LifecycleRules.mayTake(Side.CONSUMER, REQUEST_REACTIVATION)).isTrue();
        assertThat(LifecycleRules.mayTake(Side.PROVIDER, REQUEST_REACTIVATION)).isFalse();
        for (LifecycleAction a : List.of(REQUEST_REVOCATION, ACCEPT_REVOCATION, REJECT_REVOCATION)) {
            assertThat(LifecycleRules.mayTake(Side.PROVIDER, a)).isTrue();
            assertThat(LifecycleRules.mayTake(Side.CONSUMER, a)).isTrue();
        }
    }

    @Test
    void reasonRequired() {
        assertThat(LifecycleRules.reasonRequired(REQUEST_REVOCATION)).isTrue();
        assertThat(LifecycleRules.reasonRequired(REJECT_REVOCATION)).isTrue();
        assertThat(LifecycleRules.reasonRequired(SUSPEND)).isTrue();
        assertThat(LifecycleRules.reasonRequired(REQUEST_REACTIVATION)).isTrue();
        assertThat(LifecycleRules.reasonRequired(TERMINATE)).isTrue();
        assertThat(LifecycleRules.reasonRequired(ACCEPT_REVOCATION)).isFalse();
        assertThat(LifecycleRules.reasonRequired(REACTIVATE)).isFalse();
    }

    @Test
    void actingSideTransitions() {
        assertThat(act(Side.CONSUMER, REQUEST_REVOCATION, ACTIVE, NONE)).contains(s(ACTIVE, REVOCATION_REQUESTED));
        assertThat(act(Side.CONSUMER, REQUEST_REVOCATION, ACTIVE, REVOCATION_PENDING))
                .isEmpty();
        assertThat(act(Side.CONSUMER, REQUEST_REVOCATION, SUSPENDED, NONE)).isEmpty();
        assertThat(act(Side.PROVIDER, ACCEPT_REVOCATION, ACTIVE, REVOCATION_PENDING))
                .contains(s(REVOKED, NONE));
        assertThat(act(Side.PROVIDER, ACCEPT_REVOCATION, ACTIVE, REVOCATION_REQUESTED))
                .isEmpty();
        assertThat(act(Side.PROVIDER, ACCEPT_REVOCATION, SUSPENDED, REVOCATION_PENDING))
                .isEmpty();
        assertThat(act(Side.PROVIDER, REJECT_REVOCATION, ACTIVE, REVOCATION_PENDING))
                .contains(s(ACTIVE, NONE));
        assertThat(act(Side.PROVIDER, REJECT_REVOCATION, ACTIVE, NONE)).isEmpty();
        assertThat(act(Side.PROVIDER, REJECT_REVOCATION, SUSPENDED, REVOCATION_PENDING))
                .isEmpty();
        assertThat(act(Side.PROVIDER, SUSPEND, ACTIVE, NONE)).contains(s(SUSPENDED, NONE));
        assertThat(act(Side.PROVIDER, SUSPEND, ACTIVE, REVOCATION_PENDING)).isEmpty();
        assertThat(act(Side.PROVIDER, SUSPEND, SUSPENDED, NONE)).isEmpty();
        assertThat(act(Side.CONSUMER, SUSPEND, ACTIVE, NONE)).isEmpty();
        assertThat(act(Side.CONSUMER, REQUEST_REACTIVATION, SUSPENDED, NONE))
                .contains(s(SUSPENDED, REACTIVATION_REQUESTED));
        assertThat(act(Side.CONSUMER, REQUEST_REACTIVATION, SUSPENDED, REACTIVATION_REQUESTED))
                .isEmpty();
        assertThat(act(Side.CONSUMER, REQUEST_REACTIVATION, ACTIVE, NONE)).isEmpty();
        assertThat(act(Side.PROVIDER, REACTIVATE, SUSPENDED, NONE)).contains(s(ACTIVE, NONE));
        assertThat(act(Side.PROVIDER, REACTIVATE, SUSPENDED, REACTIVATION_PENDING))
                .contains(s(ACTIVE, NONE));
        assertThat(act(Side.PROVIDER, REACTIVATE, SUSPENDED, REACTIVATION_REQUESTED))
                .isEmpty();
        assertThat(act(Side.PROVIDER, REACTIVATE, ACTIVE, NONE)).isEmpty();
        assertThat(act(Side.PROVIDER, TERMINATE, ACTIVE, NONE)).contains(s(TERMINATED, NONE));
        assertThat(act(Side.PROVIDER, TERMINATE, SUSPENDED, REACTIVATION_PENDING))
                .contains(s(TERMINATED, NONE));
        assertThat(act(Side.PROVIDER, TERMINATE, PENDING, NONE)).isEmpty();
        assertThat(act(Side.PROVIDER, TERMINATE, REVOKED, NONE)).isEmpty();
    }

    @Test
    void receivingSideTransitions() {
        assertThat(receive(Side.PROVIDER, REQUEST_REVOCATION, ACTIVE, NONE)).contains(s(ACTIVE, REVOCATION_PENDING));
        assertThat(receive(Side.PROVIDER, REQUEST_REVOCATION, ACTIVE, REVOCATION_PENDING))
                .isEmpty();
        assertThat(receive(Side.PROVIDER, REQUEST_REVOCATION, SUSPENDED, NONE)).isEmpty();
        assertThat(receive(Side.CONSUMER, ACCEPT_REVOCATION, ACTIVE, REVOCATION_REQUESTED))
                .contains(s(REVOKED, NONE));
        assertThat(receive(Side.CONSUMER, ACCEPT_REVOCATION, ACTIVE, REVOCATION_PENDING))
                .isEmpty();
        assertThat(receive(Side.CONSUMER, ACCEPT_REVOCATION, SUSPENDED, REVOCATION_REQUESTED))
                .isEmpty();
        assertThat(receive(Side.CONSUMER, REJECT_REVOCATION, ACTIVE, REVOCATION_REQUESTED))
                .contains(s(ACTIVE, NONE));
        assertThat(receive(Side.CONSUMER, REJECT_REVOCATION, ACTIVE, NONE)).isEmpty();
        assertThat(receive(Side.CONSUMER, REJECT_REVOCATION, SUSPENDED, REVOCATION_REQUESTED))
                .isEmpty();
        assertThat(receive(Side.CONSUMER, SUSPEND, ACTIVE, NONE)).contains(s(SUSPENDED, NONE));
        assertThat(receive(Side.CONSUMER, SUSPEND, ACTIVE, REVOCATION_REQUESTED))
                .isEmpty();
        assertThat(receive(Side.CONSUMER, SUSPEND, SUSPENDED, NONE)).isEmpty();
        assertThat(receive(Side.PROVIDER, REQUEST_REACTIVATION, SUSPENDED, NONE))
                .contains(s(SUSPENDED, REACTIVATION_PENDING));
        assertThat(receive(Side.PROVIDER, REQUEST_REACTIVATION, SUSPENDED, REACTIVATION_PENDING))
                .isEmpty();
        assertThat(receive(Side.PROVIDER, REQUEST_REACTIVATION, ACTIVE, NONE)).isEmpty();
        assertThat(receive(Side.CONSUMER, REACTIVATE, SUSPENDED, NONE)).contains(s(ACTIVE, NONE));
        assertThat(receive(Side.CONSUMER, REACTIVATE, SUSPENDED, REACTIVATION_REQUESTED))
                .contains(s(ACTIVE, NONE));
        assertThat(receive(Side.CONSUMER, REACTIVATE, SUSPENDED, REACTIVATION_PENDING))
                .isEmpty();
        assertThat(receive(Side.CONSUMER, REACTIVATE, ACTIVE, NONE)).isEmpty();
        assertThat(receive(Side.CONSUMER, TERMINATE, ACTIVE, NONE)).contains(s(TERMINATED, NONE));
        assertThat(receive(Side.CONSUMER, TERMINATE, SUSPENDED, NONE)).contains(s(TERMINATED, NONE));
        assertThat(receive(Side.CONSUMER, TERMINATE, PENDING, NONE)).isEmpty();
    }

    @Test
    void allowedListsAndOtherSide() {
        assertThat(LifecycleRules.allowed(Side.PROVIDER, s(ACTIVE, NONE)))
                .containsExactly(REQUEST_REVOCATION, SUSPEND, TERMINATE);
        assertThat(LifecycleRules.allowed(Side.CONSUMER, s(ACTIVE, NONE))).containsExactly(REQUEST_REVOCATION);
        assertThat(LifecycleRules.allowed(Side.CONSUMER, s(SUSPENDED, NONE))).containsExactly(REQUEST_REACTIVATION);
        assertThat(LifecycleRules.allowed(Side.PROVIDER, s(PENDING, NONE))).isEmpty();
        assertThat(LifecycleRules.other(Side.PROVIDER)).isEqualTo(Side.CONSUMER);
        assertThat(LifecycleRules.other(Side.CONSUMER)).isEqualTo(Side.PROVIDER);
    }

    @Test
    void availableActions() {
        UsageContract offer = UsageContract.create("c1", Side.CONSUMER, NOW);
        offer.establish(EstablishmentStatus.CREATED);
        offer.offerStatus = OfferStatus.CREATED;
        assertThat(AvailableActions.of(offer, true, false)).containsExactly("ACCEPT_OFFER", "REJECT_OFFER");
        assertThat(AvailableActions.of(offer, false, false)).isEmpty();
        offer.offerStatus = OfferStatus.ACCEPTED;
        assertThat(AvailableActions.of(offer, true, false)).isEmpty();
        offer.offerStatus = OfferStatus.CREATED;
        offer.establishmentStatus = EstablishmentStatus.FINALIZING;
        assertThat(AvailableActions.of(offer, true, false)).isEmpty();
        offer.establishmentStatus = EstablishmentStatus.CREATED;
        offer.lifecycleStatus = ACTIVE;
        assertThat(AvailableActions.of(offer, true, false)).containsExactly("REQUEST_REVOCATION");

        UsageContract provider = UsageContract.create("p1", Side.PROVIDER, NOW);
        provider.establish(EstablishmentStatus.CREATED);
        provider.offerStatus = OfferStatus.CREATED;
        assertThat(AvailableActions.of(provider, true, false)).isEmpty();
        provider.establish(EstablishmentStatus.FINALIZED);
        assertThat(AvailableActions.of(provider, true, true))
                .containsExactly("REQUEST_REVOCATION", "SUSPEND", "TERMINATE", "UPDATE_CONSENT");
        assertThat(AvailableActions.of(offer, true, true)).doesNotContain("UPDATE_CONSENT");
    }

    @Test
    void usageContractState() {
        UsageContract c = UsageContract.create("id", Side.PROVIDER, NOW);
        assertThat(c.contractNegotiationId).isEqualTo("id");
        assertThat(c.side).isEqualTo(Side.PROVIDER);
        assertThat(c.createdDate).isEqualTo(NOW);
        assertThat(c.lastUpdatedDate).isEqualTo(NOW);
        assertThat(c.lifecycleStatus).isEqualTo(PENDING);
        assertThat(c.processStatus).isEqualTo(NONE);
        c.processStatus = REVOCATION_PENDING;
        c.establish(EstablishmentStatus.FINALIZED);
        assertThat(c.lifecycleStatus).isEqualTo(ACTIVE);
        assertThat(c.processStatus).isEqualTo(NONE);
        assertThat(c.isFinal()).isTrue();
        assertThat(c.isActive()).isTrue();
        c.lifecycleStatus = SUSPENDED;
        assertThat(c.isActive()).isTrue();
        c.lifecycleStatus = REVOKED;
        assertThat(c.isActive()).isFalse();
        c.processStatus = REVOCATION_PENDING;
        c.establish(EstablishmentStatus.TERMINATED);
        assertThat(c.lifecycleStatus).isEqualTo(TERMINATED);
        assertThat(c.processStatus).isEqualTo(NONE);
        assertThat(c.isFinal()).isTrue();
        assertThat(c.isActive()).isFalse();
        c.establish(EstablishmentStatus.FINALIZING);
        assertThat(c.lifecycleStatus).isEqualTo(PENDING);
        assertThat(c.isFinal()).isFalse();
        c.lifecycleStatus = ACTIVE;
        assertThat(c.isActive()).isFalse();
        c.establish(EstablishmentStatus.INITIATED);
        assertThat(c.isFinal()).isFalse();

        c.recordValidation(ValidationResult.REJECTED, RejectionReason.CONTRACT_VALIDITY_ISSUE, "d", NOW);
        assertThat(c.validationResult).isEqualTo(ValidationResult.REJECTED);
        assertThat(c.rejectionReason).isEqualTo(RejectionReason.CONTRACT_VALIDITY_ISSUE);
        assertThat(c.validationDetail).isEqualTo("d");
        assertThat(c.validatedAt).isEqualTo(NOW);
        c.recordValidation(ValidationResult.PENDING, null, null, NOW);
        assertThat(c.validatedAt).isNull();

        c.recordRequest(SUSPEND, "why", RequestedBy.COUNTERPARTY, NOW);
        assertThat(c.lastRequestAction).isEqualTo(SUSPEND);
        assertThat(c.lastRequestReason).isEqualTo("why");
        assertThat(c.lastRequestBy).isEqualTo(RequestedBy.COUNTERPARTY);
        assertThat(c.lastRequestDate).isEqualTo(NOW);

        assertThat(c.decisionRunning(NOW, Duration.ofSeconds(60))).isFalse();
        c.decisionStartedAt = NOW.minusSeconds(30);
        assertThat(c.decisionRunning(NOW, Duration.ofSeconds(60))).isTrue();
        c.decisionStartedAt = NOW.minusSeconds(60);
        assertThat(c.decisionRunning(NOW, Duration.ofSeconds(60))).isFalse();
        c.decisionStartedAt = NOW.minusSeconds(59);
        assertThat(c.decisionRunning(NOW, Duration.ofSeconds(60))).isTrue();
    }

    @Test
    void enumsHelpers() {
        assertThat(OfferStatus.ACCEPTED.wireValue()).isEqualTo("APPROVED");
        assertThat(OfferStatus.CREATED.wireValue()).isEqualTo("CREATED");
        assertThat(OfferStatus.REJECTED.wireValue()).isEqualTo("REJECTED");
        assertThat(RejectionReason.trustIssue(Side.PROVIDER))
                .isEqualTo(RejectionReason.CONSUMER_CREDENTIAL_TRUST_ISSUE);
        assertThat(RejectionReason.trustIssue(Side.CONSUMER))
                .isEqualTo(RejectionReason.PROVIDER_CREDENTIAL_TRUST_ISSUE);
        assertThat(RejectionReason.invalidSignature(Side.PROVIDER))
                .isEqualTo(RejectionReason.INVALID_CONSUMER_SIGNATURE);
        assertThat(RejectionReason.invalidSignature(Side.CONSUMER))
                .isEqualTo(RejectionReason.INVALID_PROVIDER_SIGNATURE);
    }

    // credential checks ---------------------------------------------------------------------

    private static UsageContract record(Side side) {
        UsageContract r = UsageContract.create("n1", side, NOW);
        r.assetId = "a1";
        r.providerId = "did:p";
        r.consumerId = "did:c";
        r.offerHash = "h1";
        return r;
    }

    private static ObjectNode subject() {
        ObjectNode s = MAPPER.createObjectNode();
        s.put("contractNegotiationId", "n1");
        s.put("assetId", "a1");
        s.put("providerId", "did:p");
        s.put("consumerId", "did:c");
        s.put("offerHash", "h1");
        return s;
    }

    private static ObjectNode vc(JsonNode subject) {
        ObjectNode vc = MAPPER.createObjectNode();
        vc.put("issuer", "did:issuer");
        vc.put("validFrom", "2026-12-20T11:00:00Z");
        vc.put("validUntil", "2027-12-20T11:00:00Z");
        vc.set("credentialSubject", subject);
        return vc;
    }

    @Test
    void providerSideChecksInOrder() {
        UsageContract r = record(Side.PROVIDER);
        assertThat(CredentialChecks.check(r, vc(subject()), null, NOW)).isEmpty();
        for (String field : List.of("assetId", "providerId", "consumerId", "offerHash")) {
            UsageContract missing = record(Side.PROVIDER);
            switch (field) {
                case "assetId" -> missing.assetId = null;
                case "providerId" -> missing.providerId = null;
                case "consumerId" -> missing.consumerId = null;
                default -> missing.offerHash = null;
            }
            assertThat(CredentialChecks.check(missing, vc(subject()), null, NOW))
                    .contains(RejectionReason.MISSING_CONTRACT_DATA);
        }
        for (String field : CredentialChecks.SUBJECT_FIELDS) {
            ObjectNode incomplete = subject();
            incomplete.remove(field);
            assertThat(CredentialChecks.check(r, vc(incomplete), null, NOW))
                    .contains(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
            ObjectNode empty = subject();
            empty.put(field, "");
            assertThat(CredentialChecks.check(r, vc(empty), null, NOW))
                    .contains(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
            ObjectNode different = subject();
            different.put(field, "other");
            assertThat(CredentialChecks.check(r, vc(different), null, NOW))
                    .contains(RejectionReason.PAYLOAD_INTEGRITY_MISMATCH);
        }
        ObjectNode noSubject = vc(subject());
        noSubject.remove("credentialSubject");
        assertThat(CredentialChecks.check(r, noSubject, null, NOW))
                .contains(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
        ObjectNode badDate = vc(subject());
        badDate.put("validFrom", "yesterday");
        assertThat(CredentialChecks.check(r, badDate, null, NOW))
                .contains(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
        ObjectNode numberDate = vc(subject());
        numberDate.put("validUntil", 5);
        assertThat(CredentialChecks.check(r, numberDate, null, NOW))
                .contains(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
        ObjectNode future = vc(subject());
        future.put("validFrom", "2026-12-20T12:05:00Z");
        assertThat(CredentialChecks.check(r, future, null, NOW)).contains(RejectionReason.CONTRACT_VALIDITY_ISSUE);
        ObjectNode expired = vc(subject());
        expired.put("validUntil", "2026-12-20T11:58:00Z");
        assertThat(CredentialChecks.check(r, expired, null, NOW)).contains(RejectionReason.CONTRACT_VALIDITY_ISSUE);
        ObjectNode noDates = vc(subject());
        noDates.remove("validFrom");
        noDates.putNull("validUntil");
        assertThat(CredentialChecks.check(r, noDates, null, NOW)).isEmpty();
        ObjectNode arr = vc(subject());
        arr.putArray("credentialSubject").add(subject());
        assertThat(CredentialChecks.check(r, arr, null, NOW)).isEmpty();
    }

    @Test
    void validityHasSixtySecondsOfSkew() {
        ObjectNode vc = vc(subject());
        vc.put("validFrom", "2026-12-20T12:00:59Z");
        vc.put("validUntil", "2026-12-20T11:59:01Z");
        assertThat(CredentialChecks.withinValidity(vc, NOW)).isTrue();
        vc.put("validFrom", "2026-12-20T12:01:00Z");
        assertThat(CredentialChecks.withinValidity(vc, NOW)).isFalse();
        vc.put("validFrom", "2026-12-20T12:00:00Z");
        vc.put("validUntil", "2026-12-20T11:59:00Z");
        assertThat(CredentialChecks.withinValidity(vc, NOW)).isFalse();
    }

    @Test
    void consumerSideNeedsOwnOfferAndAgreement() {
        UsageContract r = record(Side.CONSUMER);
        ObjectNode own = vc(subject());
        ObjectNode withAgreement = subject();
        withAgreement.put("contractAgreementId", "AB-1");
        assertThat(CredentialChecks.check(r, vc(withAgreement), null, NOW))
                .contains(RejectionReason.MISSING_CONTRACT_DATA);
        assertThat(CredentialChecks.check(r, vc(withAgreement), MAPPER.createObjectNode(), NOW))
                .contains(RejectionReason.MISSING_CONTRACT_DATA);
        assertThat(CredentialChecks.check(r, vc(subject()), own, NOW))
                .contains(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
        assertThat(CredentialChecks.check(r, vc(withAgreement), own, NOW)).isEmpty();
        r.contractAgreementId = "ab-1";
        assertThat(CredentialChecks.check(r, vc(withAgreement), own, NOW)).isEmpty();
        r.contractAgreementId = "other";
        assertThat(CredentialChecks.check(r, vc(withAgreement), own, NOW))
                .contains(RejectionReason.PAYLOAD_INTEGRITY_MISMATCH);
        r.contractAgreementId = null;
        ObjectNode ownSubject = subject();
        ownSubject.put("offerHash", "h2");
        assertThat(CredentialChecks.check(r, vc(withAgreement), vc(ownSubject), NOW))
                .contains(RejectionReason.PAYLOAD_INTEGRITY_MISMATCH);
    }

    @Test
    void readers() {
        ObjectNode vc = MAPPER.createObjectNode();
        vc.put("issuer", "did:a");
        assertThat(CredentialChecks.issuer(vc)).isEqualTo("did:a");
        vc.putObject("issuer").put("id", "did:b");
        assertThat(CredentialChecks.issuer(vc)).isEqualTo("did:b");
        vc.put("issuer", 3);
        assertThat(CredentialChecks.issuer(vc)).isNull();
        vc.remove("issuer");
        assertThat(CredentialChecks.issuer(vc)).isNull();
        assertThat(CredentialChecks.text(null, "x")).isNull();
        vc.put("n", 1);
        assertThat(CredentialChecks.text(vc, "n")).isNull();
        assertThat(CredentialChecks.subject(null)).isNull();
        vc.putArray("credentialSubject");
        assertThat(CredentialChecks.subject(vc)).isNull();
        vc.put("credentialSubject", "text");
        assertThat(CredentialChecks.subject(vc)).isNull();
        assertThat(CredentialChecks.date(null, "validFrom")).isNull();
        vc.put("validFrom", "2026-12-20T12:00:00+01:00");
        assertThat(CredentialChecks.date(vc, "validFrom")).isEqualTo(Instant.parse("2026-12-20T11:00:00Z"));
        vc.put("validFrom", true);
        assertThatThrownBy(() -> CredentialChecks.date(vc, "validFrom")).isInstanceOf(IllegalArgumentException.class);
        assertThat(CredentialChecks.CLOCK_SKEW).isEqualTo(Duration.ofSeconds(60));
    }
}

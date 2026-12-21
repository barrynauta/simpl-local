package eu.simpl.contract.manager.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.domain.LifecycleStatus;
import eu.simpl.contract.manager.domain.RejectionReason;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.domain.ValidationResult;
import org.junit.jupiter.api.Test;

/** Validation of received usage contract VCs on both sides (D16 to D19), provider signing and confirmation. */
class ValidationIT extends CmIntegrationTest {

    @Test
    void providerValidatesSignsAndIsConfirmed() throws Exception {
        String n = id("p");
        String asset = id("asset");
        String agreement = providerCreated(n, CONSUMER, asset);
        verify(n, credential(subject(n, asset, SELF, CONSUMER, HASH)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INITIATED"));
        UsageContract c = await(n, r -> r.getProviderSignatureDate() != null);
        assertThat(c.getValidationResult()).isEqualTo(ValidationResult.SUCCESS);
        assertThat(c.getEstablishmentStatus()).isEqualTo(EstablishmentStatus.FINALIZING);
        assertThat(c.getExpirationDate()).isNotNull();
        awaitCalls("connector", "/notifications/" + n, 2);
        assertThat(FAKE.calls("connector", "/notifications/" + n).get(1).body()).contains("USAGE_CONTRACT_SIGNED");
        assertThat(FAKE.calls("signer", "/signatures").get(0).body()).contains(agreement);
        verify(n, credential(subject(n, asset, SELF, CONSUMER, HASH))).andExpect(status().isConflict());
        call(
                        patch(API + "/agreements/" + agreement + "/definitions/def-1/status"),
                        key(CONNECTOR),
                        "{\"status\":\"FINALIZED\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FINALIZED"));
        c = repository.find(n).orElseThrow();
        assertThat(c.getLifecycleStatus()).isEqualTo(LifecycleStatus.ACTIVE);
        call(post(API + "/credentials/agreements/" + agreement + "/definitions/def-1/issue"), key(CONNECTOR), null)
                .andExpect(status().isConflict());
    }

    @Test
    void providerIssueEndpointSignsAfterSuccess() throws Exception {
        String n = id("p");
        String agreement = providerCreated(n, CONSUMER, id("asset"));
        call(post(API + "/credentials/agreements/" + agreement + "/definitions/def-1/issue"), key(CONNECTOR), null)
                .andExpect(status().isConflict());
        UsageContract c = repository.find(n).orElseThrow();
        c.setEstablishmentStatus(EstablishmentStatus.FINALIZING);
        c.providerValidationSucceeded(c.getLastUpdatedDate());
        c.setConsumerCredential(credential(subject(n, c.getAssetId(), SELF, CONSUMER, HASH)));
        repository.update(c);
        FAKE.status("signer", 500);
        call(post(API + "/credentials/agreements/" + agreement + "/definitions/def-1/issue"), key(CONNECTOR), null)
                .andExpect(status().isInternalServerError());
        FAKE.status("signer", 0);
        call(post(API + "/credentials/agreements/" + agreement + "/definitions/def-1/issue"), key(CONNECTOR), null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("FINALIZING"));
        assertThat(repository.find(n).orElseThrow().getProviderSignatureDate()).isNotNull();
        call(post(API + "/credentials/agreements/" + uuid() + "/definitions/def-1/issue"), key(CONNECTOR), null)
                .andExpect(status().isNotFound());
    }

    @Test
    void providerRejectsAWrongHashAndEmailsTheConsumer() throws Exception {
        String n = id("p");
        String asset = id("asset");
        providerCreated(n, CONSUMER, asset);
        FAKE.email(CONSUMER, "consumer@example.test");
        verify(n, credential(subject(n, asset, SELF, CONSUMER, "1".repeat(64)))).andExpect(status().isOk());
        UsageContract c = awaitResult(n);
        assertThat(c.getValidationResult()).isEqualTo(ValidationResult.REJECTED);
        assertThat(c.getRejectionReason()).isEqualTo(RejectionReason.PAYLOAD_INTEGRITY_MISMATCH);
        assertThat(c.getEstablishmentStatus()).isEqualTo(EstablishmentStatus.TERMINATED);
        awaitCalls("connector", "/notifications/" + n, 2);
        assertThat(FAKE.calls("connector", "/notifications/" + n).get(1).body()).contains("NEGOTIATION_TERMINATED");
        org.mockito.Mockito.verify(kafka, org.mockito.Mockito.timeout(2000))
                .send(org.mockito.ArgumentMatchers.any(org.apache.kafka.clients.producer.ProducerRecord.class));
        details(n).andExpect(jsonPath("$.validation.result").value("REJECTED"));
    }

    @Test
    void rejectionsFollowTheCheckOrder() throws Exception {
        assertRejected(
                c -> FAKE.issuer("did:web:untrusted.test"),
                RejectionReason.trustIssue(eu.simpl.contract.manager.domain.Side.PROVIDER));
        assertRejected(c -> FAKE.validDays(-2), RejectionReason.CONTRACT_VALIDITY_ISSUE);
        assertRejected(
                c -> FAKE.validationResult("INVALID"),
                RejectionReason.invalidSignature(eu.simpl.contract.manager.domain.Side.PROVIDER));
        assertRejected(
                c -> FAKE.override(
                        "vc-issuer",
                        call -> call.path().endsWith("/status")
                                ? new eu.simpl.contract.common.FakeNeighbours.Answer(200, "{\"status\":\"REVOKED\"}")
                                : null),
                RejectionReason.trustIssue(eu.simpl.contract.manager.domain.Side.PROVIDER));
    }

    private void assertRejected(java.util.function.Consumer<Void> setup, RejectionReason reason) throws Exception {
        FAKE.reset();
        String n = id("p");
        String asset = id("asset");
        providerCreated(n, CONSUMER, asset);
        setup.accept(null);
        String vc = credential(subject(n, asset, SELF, CONSUMER, HASH));
        verify(n, vc).andExpect(status().isOk());
        UsageContract c = awaitResult(n);
        assertThat(c.getValidationResult()).isEqualTo(ValidationResult.REJECTED);
        assertThat(c.getRejectionReason()).isEqualTo(reason);
    }

    @Test
    void malformedSubjectIsASchemaRejection() throws Exception {
        String n = id("p");
        providerCreated(n, CONSUMER, "a");
        verify(n, credential("{\"contractNegotiationId\":\"" + n + "\"}")).andExpect(status().isOk());
        assertThat(awaitResult(n).getRejectionReason()).isEqualTo(RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE);
    }

    @Test
    void anExistingUsageContractRejectsTheSecond() throws Exception {
        String asset = id("asset");
        String first = id("p");
        providerCreated(first, CONSUMER, asset);
        UsageContract c = repository.find(first).orElseThrow();
        c.finalizeAgreement(c.getLastUpdatedDate());
        repository.update(c);
        String n = id("p");
        providerCreated(n, CONSUMER, asset);
        verify(n, credential(subject(n, asset, SELF, CONSUMER, HASH))).andExpect(status().isOk());
        assertThat(awaitResult(n).getRejectionReason()).isEqualTo(RejectionReason.EXISTING_USAGE_CONTRACT);
    }

    @Test
    void aDependencyFailureIsFailedAndCanBeRetried() throws Exception {
        String n = id("p");
        String asset = id("asset");
        providerCreated(n, CONSUMER, asset);
        FAKE.status("signer", 500);
        verify(n, credential(subject(n, asset, SELF, CONSUMER, HASH))).andExpect(status().isOk());
        UsageContract c = awaitResult(n);
        assertThat(c.getValidationResult()).isEqualTo(ValidationResult.FAILED);
        assertThat(c.getRejectionReason()).isEqualTo(RejectionReason.TECHNICAL_VALIDATION_ERROR);
        awaitCalls("connector", "/notifications/" + n, 2);
        assertThat(FAKE.calls("connector", "/notifications/" + n).get(1).body()).contains("VALIDATION_FAILED");
        FAKE.reset();
        Thread.sleep(150);
        verify(n, credential(subject(n, asset, SELF, CONSUMER, HASH))).andExpect(status().isOk());
        assertThat(await(n, r -> r.getProviderSignatureDate() != null).getValidationResult())
                .isEqualTo(ValidationResult.SUCCESS);
    }

    @Test
    void anUndecidedSignatureIsFailed() throws Exception {
        String n = id("p");
        String asset = id("asset");
        providerCreated(n, CONSUMER, asset);
        FAKE.validationResult("UNKNOWN");
        verify(n, credential(subject(n, asset, SELF, CONSUMER, HASH))).andExpect(status().isOk());
        assertThat(awaitResult(n).getValidationResult()).isEqualTo(ValidationResult.FAILED);
    }

    @Test
    void consumerValidatesStoresAndFinalises() throws Exception {
        String n = id("c");
        String asset = id("asset");
        String agreement = uuid();
        consumerAccepted(n, agreement, asset);
        String subject =
                subject(n, asset, PROVIDER, SELF, HASH).replace("}", ",\"contractAgreementId\":\"" + agreement + "\"}");
        verify(n, credential(subject)).andExpect(status().isOk());
        UsageContract c = awaitResult(n);
        assertThat(c.getValidationResult()).isEqualTo(ValidationResult.SUCCESS);
        assertThat(c.getEstablishmentStatus()).isEqualTo(EstablishmentStatus.FINALIZED);
        assertThat(c.getLifecycleStatus()).isEqualTo(LifecycleStatus.ACTIVE);
        assertThat(FAKE.calls("wallet", "/credentials")).hasSize(2);
        awaitCalls("connector", "/notifications/" + n, 2);
        assertThat(FAKE.calls("connector", "/notifications/" + n).get(1).body()).contains("USAGE_CONTRACT_CONFIRMED");
    }

    @Test
    void consumerWalletFailureIsFailed() throws Exception {
        String n = id("c");
        String asset = id("asset");
        consumerAccepted(n, uuid(), asset);
        FAKE.status("wallet", 507);
        verify(n, credential(subject(n, asset, PROVIDER, SELF, HASH))).andExpect(status().isOk());
        UsageContract c = awaitResult(n);
        assertThat(c.getValidationResult()).isEqualTo(ValidationResult.FAILED);
        assertThat(c.getEstablishmentStatus()).isEqualTo(EstablishmentStatus.FINALIZING);
    }

    @Test
    void verificationRequestsAreChecked() throws Exception {
        verify("unknown-1", credential(subject("unknown-1", "a", SELF, CONSUMER, HASH)))
                .andExpect(status().isNotFound());
        verify(id("p"), "{\"type\":[\"VerifiableCredential\"]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(3));
        String n = id("c");
        consumerOffer(n, uuid(), "a");
        verify(n, credential(subject(n, "a", PROVIDER, SELF, HASH))).andExpect(status().isConflict());
    }
}

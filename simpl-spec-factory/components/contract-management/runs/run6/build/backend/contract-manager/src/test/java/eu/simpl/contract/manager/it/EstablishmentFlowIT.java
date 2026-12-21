package eu.simpl.contract.manager.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.domain.LifecycleStatus;
import eu.simpl.contract.manager.domain.OfferStatus;
import eu.simpl.contract.manager.domain.UsageContract;
import org.junit.jupiter.api.Test;

/** Existence check, create, offer receipt, accept and reject, status changes and reads (D6, D11 to D14, D40). */
class EstablishmentFlowIT extends CmIntegrationTest {

    @Test
    void existenceCheckRegistersInitiatedAndNotifiesTheConnector() throws Exception {
        String n = id("p");
        connectorPost("/agreements/" + n + "/search", "{\"consumerId\":\"" + CONSUMER + "\",\"assetId\":\"a-1\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeContractFound").value(false));
        assertThat(repository.find(n).orElseThrow().getEstablishmentStatus()).isEqualTo(EstablishmentStatus.INITIATED);
        awaitCalls("connector", "/notifications/" + n, 1);
        assertThat(FAKE.calls("connector", "/notifications/" + n).get(0).body()).contains("EXISTENCE_CHECK_COMPLETED");
    }

    @Test
    void existenceCheckFindsAnActiveUsageContractAndTerminates() throws Exception {
        String asset = id("asset");
        String active = id("p");
        String agreement = providerCreated(active, CONSUMER, asset);
        UsageContract c = repository.find(active).orElseThrow();
        c.finalizeAgreement(c.getLastUpdatedDate());
        repository.update(c);
        String n = id("p");
        connectorPost(
                        "/agreements/" + n + "/search",
                        "{\"consumerId\":\"" + CONSUMER + "\",\"assetId\":\"" + asset + "\"}")
                .andExpect(jsonPath("$.activeContractFound").value(true))
                .andExpect(jsonPath("$.contractAgreementId").value(agreement))
                .andExpect(jsonPath("$.contractDefinitionId").value("def-1"));
        assertThat(repository.find(n).orElseThrow().getEstablishmentStatus()).isEqualTo(EstablishmentStatus.TERMINATED);
    }

    @Test
    void existenceCheckValidatesTheBody() throws Exception {
        connectorPost("/agreements/" + id("p") + "/search", "{\"assetId\":\"a-1\",\"extra\":1}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:badRequest"))
                .andExpect(jsonPath("$.errors.length()").value(2));
        connectorPost("/agreements/bad%20id/search", "{\"consumerId\":\"c\",\"assetId\":\"a\"}")
                .andExpect(status().isBadRequest());
        connectorPost("/agreements/" + id("p") + "/search", "[1]").andExpect(status().isBadRequest());
        connectorPost("/agreements/" + id("p") + "/search", "{nope").andExpect(status().isBadRequest());
    }

    @Test
    void createAnswers201AndSendsTheOffer() throws Exception {
        String n = id("p");
        String agreement = uuid();
        connectorPost(
                        "/credentials/agreements/" + agreement + "/definitions/def-1/create",
                        createBody(n, CONSUMER, "a"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.contractAgreementId").value(agreement));
        awaitCalls("connector", "/notifications/" + n, 1);
        assertThat(FAKE.calls("connector", "/notifications/" + n).get(0).body())
                .contains("OFFER_CREATED")
                .contains(HASH);
        connectorPost(
                        "/credentials/agreements/" + agreement + "/definitions/def-1/create",
                        createBody(id("p"), CONSUMER, "a"))
                .andExpect(status().isConflict());
        connectorPost("/credentials/agreements/" + uuid() + "/definitions/def-1/create", createBody(n, CONSUMER, "a"))
                .andExpect(status().isConflict());
    }

    @Test
    void createRefusesAWrongHashOrHtmlOutsideTheAllowList() throws Exception {
        String path = "/credentials/agreements/" + uuid() + "/definitions/def-1/create";
        connectorPost(path, createBody(id("p"), CONSUMER, "a").replace(HASH, "0".repeat(64)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("hash"));
        String script = "<p>x</p><script>alert(1)</script>";
        String body = createBody(id("p"), CONSUMER, "a")
                .replace(HR, script)
                .replace(HASH, eu.simpl.contract.common.TextRules.sha256Hex(script));
        connectorPost(path, body).andExpect(status().isBadRequest());
        connectorPost("/credentials/agreements/not-a-uuid/definitions/def-1/create", createBody(id("p"), CONSUMER, "a"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void offerReceiptCreatesTheConsumerRecordAfterTheUiBackend() throws Exception {
        String n = id("c");
        connectorPost("/contractOffers/" + n, offerBody(uuid(), "a"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INITIATED"));
        UsageContract c = repository.find(n).orElseThrow();
        assertThat(c.getOfferStatus()).isEqualTo(OfferStatus.CREATED);
        assertThat(c.getLifecycleStatus()).isEqualTo(LifecycleStatus.PENDING);
        assertThat(FAKE.calls("contract-ui", "/contractOffers/" + n)).hasSize(1);
        connectorPost("/contractOffers/" + n, offerBody(uuid(), "a")).andExpect(status().isConflict());
    }

    @Test
    void offerReceiptStoresNothingWhenTheUiBackendFails() throws Exception {
        String n = id("c");
        FAKE.status("contract-ui", 500);
        connectorPost("/contractOffers/" + n, offerBody(uuid(), "a")).andExpect(status().isInternalServerError());
        FAKE.status("contract-ui", 409);
        connectorPost("/contractOffers/" + n, offerBody(uuid(), "a")).andExpect(status().isInternalServerError());
        FAKE.status("contract-ui", 404);
        connectorPost("/contractOffers/" + n, offerBody(uuid(), "a")).andExpect(status().isInternalServerError());
        assertThat(repository.find(n)).isEmpty();
        connectorPost(
                        "/contractOffers/" + n,
                        offerBody(uuid(), "a").replace("\"hash\"", "\"status\":\"APPROVED\",\"hash\""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void acceptSignsStoresAndCallsTheConnector() throws Exception {
        String n = id("c");
        consumerOffer(n, uuid(), "a");
        call(patch(API + "/contractOffers/" + n + "/accept"), key(UI_BACKEND), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INITIATED"));
        UsageContract c = repository.find(n).orElseThrow();
        assertThat(c.getEstablishmentStatus()).isEqualTo(EstablishmentStatus.FINALIZING);
        assertThat(c.getOfferStatus()).isEqualTo(OfferStatus.ACCEPTED);
        assertThat(c.getConsumerSignatureDate()).isNotNull();
        assertThat(FAKE.calls("vc-issuer", "/credentials")).hasSize(1);
        assertThat(FAKE.calls("signer", "/signatures")).hasSize(1);
        assertThat(FAKE.calls("wallet", "/credentials")).hasSize(1);
        assertThat(FAKE.calls("connector", "/signed/" + n + "/true")).hasSize(1);
        awaitCalls("connector", "/notifications/" + n, 1);
        assertThat(FAKE.calls("connector", "/notifications/" + n).get(0).body())
                .contains("USAGE_CONTRACT_OFFER_SIGNED");
        call(patch(API + "/contractOffers/" + n + "/accept"), key(UI_BACKEND), null)
                .andExpect(status().isConflict());
        details(n)
                .andExpect(jsonPath("$.offerStatus").value("ACCEPTED"))
                .andExpect(jsonPath("$.processStatus").value("ACCEPTED"));
    }

    @Test
    void acceptFailureRecordsNothingAndNamesTheWalletProblem() throws Exception {
        String n = id("c");
        consumerOffer(n, uuid(), "a");
        FAKE.status("wallet", 507);
        call(patch(API + "/contractOffers/" + n + "/accept"), key(UI_BACKEND), null)
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("Secure storage location is full"));
        UsageContract c = repository.find(n).orElseThrow();
        assertThat(c.getOfferStatus()).isEqualTo(OfferStatus.CREATED);
        assertThat(c.getDecisionStartedAt()).isNull();
        FAKE.status("wallet", 503);
        call(patch(API + "/contractOffers/" + n + "/accept"), key(UI_BACKEND), null)
                .andExpect(jsonPath("$.detail").value("Secure storage location unavailable"));
        FAKE.status("wallet", 500);
        call(patch(API + "/contractOffers/" + n + "/accept"), key(UI_BACKEND), null)
                .andExpect(jsonPath("$.detail").value("Secure storage location is corrupted"));
        FAKE.status("wallet", 0);
        FAKE.status("connector", 500);
        call(patch(API + "/contractOffers/" + n + "/accept"), key(UI_BACKEND), null)
                .andExpect(status().isInternalServerError());
        assertThat(repository.find(n).orElseThrow().getOfferStatus()).isEqualTo(OfferStatus.CREATED);
    }

    @Test
    void rejectTerminatesAndRunningDecisionsConflict() throws Exception {
        String n = id("c");
        consumerOffer(n, uuid(), "a");
        UsageContract c = repository.find(n).orElseThrow();
        c.setDecisionStartedAt(java.time.Instant.now());
        repository.update(c);
        call(patch(API + "/contractOffers/" + n + "/reject"), key(UI_BACKEND), null)
                .andExpect(status().isConflict());
        c = repository.find(n).orElseThrow();
        c.setDecisionStartedAt(java.time.Instant.now().minusSeconds(120));
        repository.update(c);
        call(patch(API + "/contractOffers/" + n + "/reject"), key(UI_BACKEND), null)
                .andExpect(status().isOk());
        c = repository.find(n).orElseThrow();
        assertThat(c.getLifecycleStatus()).isEqualTo(LifecycleStatus.TERMINATED);
        assertThat(c.getOfferStatus()).isEqualTo(OfferStatus.REJECTED);
        assertThat(FAKE.calls("connector", "/signed/" + n + "/false")).hasSize(1);
        call(patch(API + "/contractOffers/" + n + "/reject"), key(UI_BACKEND), null)
                .andExpect(status().isConflict());
        call(patch(API + "/contractOffers/unknown-1/reject"), key(UI_BACKEND), null)
                .andExpect(status().isNotFound());
        call(patch(API + "/contractOffers/" + n + "/approve"), key(UI_BACKEND), null)
                .andExpect(status().isBadRequest());
        call(patch(API + "/contractOffers/" + n + "/reject"), key(CONNECTOR), null)
                .andExpect(status().isForbidden());
    }

    @Test
    void decisionOnAProviderRecordConflicts() throws Exception {
        String n = id("p");
        providerCreated(n, CONSUMER, "a");
        call(patch(API + "/contractOffers/" + n + "/accept"), key(UI_BACKEND), null)
                .andExpect(status().isConflict());
    }

    @Test
    void anInitiatedRecordIsReachedThroughTheIdsOfTheExistenceCheck() throws Exception {
        String n = id("p");
        String agreement = uuid();
        connectorPost(
                        "/agreements/" + n + "/search",
                        "{\"consumerId\":\"" + CONSUMER + "\",\"assetId\":\"" + id("asset")
                                + "\",\"contractAgreementId\":\"" + agreement
                                + "\",\"contractDefinitionId\":\"def-9\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeContractFound").value(false));
        String statusPath = API + "/agreements/" + agreement + "/definitions/def-9/status";
        call(patch(statusPath), key(CONNECTOR), "{\"status\":\"FINALIZED\"}").andExpect(status().isConflict());
        connectorPost("/credentials/agreements/" + agreement + "/definitions/def-9/issue", null)
                .andExpect(status().isConflict());
        call(patch(statusPath), key(CONNECTOR), "{\"status\":\"TERMINATED\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TERMINATED"));
        assertThat(repository.find(n).orElseThrow().getEstablishmentStatus()).isEqualTo(EstablishmentStatus.TERMINATED);
    }

    @Test
    void statusTerminatesAnEstablishmentAndConfirmsOnlyFinalisedRecords() throws Exception {
        String n = id("p");
        String agreement = providerCreated(n, CONSUMER, "a");
        String path = API + "/agreements/" + agreement + "/definitions/def-1/status";
        call(patch(path), key(CONNECTOR), "{\"status\":\"FINALIZED\"}").andExpect(status().isConflict());
        call(patch(path), key(CONNECTOR), "{\"status\":\"CREATED\"}").andExpect(status().isBadRequest());
        call(patch(path), key(CONNECTOR), "{\"status\":\"TERMINATED\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TERMINATED"));
        call(patch(path), key(CONNECTOR), "{\"status\":\"TERMINATED\"}").andExpect(status().isConflict());
        call(
                        patch(API + "/agreements/" + uuid() + "/definitions/def-1/status"),
                        key(CONNECTOR),
                        "{\"status\":\"TERMINATED\"}")
                .andExpect(status().isNotFound());
        call(
                        patch(API + "/agreements/" + agreement + "/definitions/other/status"),
                        key(CONNECTOR),
                        "{\"status\":\"TERMINATED\"}")
                .andExpect(status().isNotFound());
    }

    @Test
    void agreementReadsAndFile() throws Exception {
        String n = id("p");
        String agreement = providerCreated(n, CONSUMER, "a");
        call(get(API + "/agreements/" + agreement), key(CONNECTOR), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.lifecycleStatus").value("PENDING"));
        call(get(API + "/agreements/" + agreement + "/file"), key(CONNECTOR), null)
                .andExpect(status().isNotFound());
        UsageContract c = repository.find(n).orElseThrow();
        c.setProviderCredential("{\"id\":\"urn:x\"}");
        c.setProviderSignatureDate(c.getLastUpdatedDate());
        repository.update(c);
        call(get(API + "/agreements/" + agreement + "/file"), key(CONNECTOR), null)
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/json"))
                .andExpect(content().string("{\"id\":\"urn:x\"}"));
        mvc.perform(get(API + "/agreements/" + agreement + "/file")
                        .with(key(CONNECTOR))
                        .header("Accept", "text/plain"))
                .andExpect(header().string("Content-Type", "text/plain"));
        call(get(API + "/agreements/" + uuid()), key(CONNECTOR), null).andExpect(status().isNotFound());
        call(get(API + "/agreements/" + agreement), key(PLAIN), null).andExpect(status().isForbidden());
    }

    @Test
    void billingSearchListsActiveProviderUsageContracts() throws Exception {
        String asset = id("asset");
        String n = id("p");
        String agreement = providerCreated(n, CONSUMER, asset);
        UsageContract c = repository.find(n).orElseThrow();
        c.finalizeAgreement(c.getLastUpdatedDate());
        repository.update(c);
        call(post(API + "/agreements/search?page=0&size=5"), key(CONNECTOR), "{\"assetId\":\"" + asset + "\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].contractAgreementId").value(agreement));
        call(post(API + "/agreements/search"), key(CONNECTOR), null).andExpect(status().isOk());
        call(post(API + "/agreements/search?size=101"), key(CONNECTOR), "{}").andExpect(status().isBadRequest());
        call(post(API + "/agreements/search?sort=x"), key(CONNECTOR), "{}").andExpect(status().isBadRequest());
        call(post(API + "/agreements/search"), key(CONNECTOR), "{\"x\":1}").andExpect(status().isBadRequest());
    }

    @Test
    void statisticsCountEveryEstablishmentStatus() throws Exception {
        providerCreated(id("p"), CONSUMER, "a");
        call(get(API + "/reporting/contractStatistics"), key(MONITORING), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usageContractsByStatus.length()").value(5))
                .andExpect(jsonPath("$.usageContractsByStatus[0].status").value("INITIATED"))
                .andExpect(jsonPath("$.generatedDate").exists());
        call(get(API + "/reporting/contractStatistics"), key(PLAIN), null).andExpect(status().isForbidden());
        call(get(API + "/reporting/contractStatistics"), key("wrong"), null).andExpect(status().isUnauthorized());
        mvc.perform(get(API + "/reporting/contractStatistics")).andExpect(status().isUnauthorized());
    }
}

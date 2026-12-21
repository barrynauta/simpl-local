package eu.simpl.contract.manager.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import eu.simpl.contract.manager.domain.LifecycleStatus;
import eu.simpl.contract.manager.domain.ProcessStatus;
import eu.simpl.contract.manager.domain.UsageContract;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

/** Lifecycle actions and messages (D7, D22, D43, D44), list and details reads (D21) and clause documents. */
class LifecycleAndQueryIT extends CmIntegrationTest {

    String activeProvider(String asset) throws Exception {
        String n = id("p");
        providerCreated(n, CONSUMER, asset);
        UsageContract c = repository.find(n).orElseThrow();
        c.finalizeAgreement(c.getLastUpdatedDate());
        repository.update(c);
        return n;
    }

    String activeConsumer() throws Exception {
        String n = id("c");
        consumerOffer(n, uuid(), "a");
        UsageContract c = repository.find(n).orElseThrow();
        c.finalizeAgreement(c.getLastUpdatedDate());
        repository.update(c);
        return n;
    }

    String message(String action, String sender, String reason) {
        return "{\"messageId\":\"" + UUID.randomUUID() + "\",\"action\":\"" + action + "\",\"senderId\":\"" + sender
                + "\",\"occurredAt\":\"2026-12-01T10:00:00Z\""
                + (reason == null ? "" : ",\"reason\":\"" + reason + "\"")
                + "}";
    }

    @Test
    void providerSuspendsReactivatesAndTerminates() throws Exception {
        String n = activeProvider("a");
        String path = API + "/usageContracts/" + n + "/actions";
        call(post(path), writer(), "{\"action\":\"SUSPEND\"}").andExpect(status().isBadRequest());
        call(post(path), writer(), "{\"action\":\"SUSPEND\",\"reason\":\"Late payment\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lifecycleStatus").value("SUSPENDED"))
                .andExpect(jsonPath("$.lastRequest.action").value("SUSPEND"));
        assertThat(FAKE.calls("counterparty", "/usageContracts/" + n + "/lifecycleMessages"))
                .hasSize(1);
        call(post(path), writer(), "{\"action\":\"SUSPEND\",\"reason\":\"Again\"}")
                .andExpect(status().isConflict());
        call(post(path), writer(), "{\"action\":\"REACTIVATE\"}").andExpect(status().isOk());
        call(post(path), writer(), "{\"action\":\"REQUEST_REACTIVATION\",\"reason\":\"x\"}")
                .andExpect(status().isConflict());
        FAKE.status("counterparty", 500);
        call(post(path), writer(), "{\"action\":\"TERMINATE\",\"reason\":\"End\"}")
                .andExpect(status().isInternalServerError());
        assertThat(repository.find(n).orElseThrow().getLifecycleStatus()).isEqualTo(LifecycleStatus.ACTIVE);
        FAKE.status("counterparty", 0);
        Thread.sleep(150);
        call(post(path), writer(), "{\"action\":\"TERMINATE\",\"reason\":\"End\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lifecycleStatus").value("TERMINATED"));
        call(post(path), reader(), "{\"action\":\"TERMINATE\",\"reason\":\"End\"}")
                .andExpect(status().isForbidden());
        call(post(API + "/usageContracts/unknown-1/actions"), writer(), "{\"action\":\"TERMINATE\",\"reason\":\"x\"}")
                .andExpect(status().isNotFound());
        call(post(path), writer(), "{\"action\":\"DELETE\"}").andExpect(status().isBadRequest());
    }

    @Test
    void consumerRevocationRoundTrip() throws Exception {
        String n = activeConsumer();
        call(post(API + "/usageContracts/" + n + "/actions"), writer(), "{\"action\":\"SUSPEND\",\"reason\":\"x\"}")
                .andExpect(status().isConflict());
        call(
                        post(API + "/usageContracts/" + n + "/actions"),
                        writer(),
                        "{\"action\":\"REQUEST_REVOCATION\",\"reason\":\"No longer needed\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processStatus").value("REVOCATION_REQUESTED"));
        String path = API + "/usageContracts/" + n + "/lifecycleMessages";
        call(post(path), key(CONNECTOR), message("ACCEPT_REVOCATION", PROVIDER, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lifecycleStatus").value("REVOKED"));
    }

    @Test
    void counterpartyMessagesAreCheckedAndIdempotent() throws Exception {
        String n = activeProvider("a");
        String path = API + "/usageContracts/" + n + "/lifecycleMessages";
        call(post(path), key(CONNECTOR), message("SUSPEND", CONSUMER, "x")).andExpect(status().isForbidden());
        call(post(path), key(CONNECTOR), message("REQUEST_REVOCATION", "did:web:other.test", "x"))
                .andExpect(status().isForbidden());
        String revocation = message("REQUEST_REVOCATION", CONSUMER, "Not needed");
        call(post(path), key(CONNECTOR), revocation)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processStatus").value("REVOCATION_PENDING"));
        call(post(path), key(CONNECTOR), revocation).andExpect(status().isOk());
        call(post(path), key(CONNECTOR), message("REQUEST_REVOCATION", CONSUMER, "Again"))
                .andExpect(status().isConflict());
        UsageContract c = repository.find(n).orElseThrow();
        assertThat(c.getProcessStatus()).isEqualTo(ProcessStatus.REVOCATION_PENDING);
        details(n).andExpect(jsonPath("$.availableActions[0]").value("ACCEPT_REVOCATION"));
        call(
                        post(API + "/usageContracts/" + n + "/actions"),
                        writer(),
                        "{\"action\":\"REJECT_REVOCATION\",\"reason\":\"Contract runs\"}")
                .andExpect(jsonPath("$.processStatus").value("NONE"));
        call(post(path), writer(), revocation).andExpect(status().isUnauthorized());
        call(post(path), key(CONNECTOR), "{\"action\":\"SUSPEND\"}").andExpect(status().isBadRequest());
        call(post(API + "/usageContracts/unknown-1/lifecycleMessages"), key(CONNECTOR), revocation)
                .andExpect(status().isNotFound());
    }

    @Test
    void listFiltersAndPages() throws Exception {
        String n = activeProvider("a");
        call(get(API + "/usageContracts?contractNegotiationId=" + n), reader(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].contractNegotiationId").value(n))
                .andExpect(jsonPath("$.items[0].availableActions.length()").value(0));
        call(
                        get(API + "/usageContracts?resourceName=weather&providerName=Provider&lifecycleStatus=ACTIVE"
                                + "&processStatus=NONE&page=0&size=100"),
                        writer(),
                        null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
        call(
                        get(API + "/usageContracts")
                                .param("lifecycleStatus", "GONE")
                                .param("contractNegotiationId", "a b")
                                .param("resourceName", "a\u0001b"),
                        reader(),
                        null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(3));
        call(get(API + "/usageContracts?page=-1"), reader(), null).andExpect(status().isBadRequest());
        call(get(API + "/usageContracts?page=1&page=2"), reader(), null).andExpect(status().isBadRequest());
        call(get(API + "/usageContracts"), norole(), null).andExpect(status().isForbidden());
        mvc.perform(get(API + "/usageContracts")).andExpect(status().isUnauthorized());
    }

    @Test
    void detailsCarryTheConsentAssertionAndDegrade() throws Exception {
        String n = activeProvider("a");
        FAKE.consent(n, "ca-1", "GRANTED");
        details(n)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consentAssertion.consentAssertionId").value("ca-1"))
                .andExpect(
                        jsonPath("$.consentAssertion.manageUrl").value("http://consent-ui.test/consentAssertions/ca-1"))
                .andExpect(jsonPath("$.availableActions").isArray());
        FAKE.status("consent", 500);
        details(n)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consentAssertion").doesNotExist());
        FAKE.status("consent", 0);
        Thread.sleep(150);
        call(get(API + "/usageContracts/" + n), reader(), null)
                .andExpect(jsonPath("$.availableActions.length()").value(0));
        call(get(API + "/usageContracts/unknown-1"), reader(), null).andExpect(status().isNotFound());
        call(get(API + "/usageContracts/" + n + "?x=1"), reader(), null).andExpect(status().isBadRequest());
    }

    @Test
    void clauseDocumentsAreTypedStoredAndRolledBack() throws Exception {
        byte[] pdf = "%PDF-1.4\n1 0 obj<<>>endobj\ntrailer<<>>\n%%EOF".getBytes(StandardCharsets.US_ASCII);
        mvc.perform(multipart(API + "/contractClauseDocuments")
                        .file(new MockMultipartFile("file", "clause.pdf", "application/pdf", pdf))
                        .with(writer()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mediaType").value("application/pdf"))
                .andExpect(jsonPath("$.hashAlgorithm").value("SHA-256"));
        mvc.perform(multipart(API + "/contractClauseDocuments")
                        .file(new MockMultipartFile("file", "clause.pdf", "application/pdf", "plain".getBytes()))
                        .with(writer()))
                .andExpect(status().isUnsupportedMediaType());
        mvc.perform(multipart(API + "/contractClauseDocuments")
                        .file(new MockMultipartFile("file", "clause.pdf", "application/pdf", new byte[0]))
                        .with(writer()))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart(API + "/contractClauseDocuments")
                        .file(new MockMultipartFile("file", "clause.pdf", "application/pdf", pdf))
                        .with(reader()))
                .andExpect(status().isForbidden());
        doThrow(new IllegalStateException("down")).when(documents).put(anyString(), any(), anyString());
        mvc.perform(multipart(API + "/contractClauseDocuments")
                        .file(new MockMultipartFile("file", "clause.pdf", "application/pdf", pdf))
                        .with(writer()))
                .andExpect(status().isInternalServerError());
    }
}

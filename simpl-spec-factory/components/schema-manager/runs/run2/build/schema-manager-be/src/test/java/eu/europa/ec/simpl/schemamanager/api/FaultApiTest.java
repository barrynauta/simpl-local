package eu.europa.ec.simpl.schemamanager.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

import eu.europa.ec.simpl.schemamanager.store.SchemaRepository;
import eu.europa.ec.simpl.schemamanager.store.StoreException;
import eu.europa.ec.simpl.schemamanager.store.WebhookRepository;
import eu.europa.ec.simpl.schemamanager.support.ApiTestBase;
import eu.europa.ec.simpl.schemamanager.support.Fixtures;
import eu.europa.ec.simpl.schemamanager.support.TestStubs;
import eu.europa.ec.simpl.schemamanager.support.Tokens;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/** D37: an internal failure answers 500 InternalServerErrorResponse and stores no change. */
class FaultApiTest extends ApiTestBase {

    @MockitoSpyBean
    SchemaRepository schemas;

    @MockitoSpyBean
    WebhookRepository webhooks;

    @AfterEach
    void restore() {
        reset(schemas, webhooks);
    }

    private static void assertInternal(Response response) {
        assertThat(response.status()).as(response.body()).isEqualTo(500);
        assertThat(response.json().path("type").asText()).isEqualTo("urn:problem-type:simpl:internalServerError");
        assertThat(response.json().path("detail").asText()).isEqualTo("Internal Server Error");
        assertThat(response.body()).doesNotContain("Exception").doesNotContain("fuseki");
    }

    @Test
    void storeFailureOnCreateStoresNothingAndSendsNothing() throws InterruptedException {
        postJson(
                "/webhooks",
                Tokens.admin(),
                "{\"targetUrl\":\"" + TestStubs.url("/hook/fault") + "\",\"events\":[\"SchemaPublished\"]}");
        doThrow(new StoreException("injected", new RuntimeException()))
                .when(schemas)
                .create(any(), any(), any());
        assertInternal(createResource("DataOne", "Data"));
        reset(schemas);
        assertThat(get("/schemas", Tokens.viewer()).json().path("total").asLong())
                .isZero();
        Thread.sleep(300);
        assertThat(TestStubs.requests("/hook/fault")).isEmpty();
        assertThat(TestStubs.requests("/apprise")).isEmpty();
    }

    @Test
    void storeFailureOnNewVersionAndRevokeKeepsTheOldState() {
        createResource("DataOne", "Data");
        doThrow(new StoreException("injected", new RuntimeException()))
                .when(schemas)
                .addVersion(any(), any(), any());
        assertInternal(newVersion("DataOne", null, Fixtures.offering("Data"), "v2"));
        doThrow(new StoreException("injected", new RuntimeException()))
                .when(schemas)
                .updateStatus(any());
        assertInternal(revoke("DataOne", null));
        reset(schemas);
        assertThat(get("/schemas/DataOne/versions", Tokens.viewer())
                        .json()
                        .path("total")
                        .asLong())
                .isEqualTo(1);
        assertThat(get("/schemas", Tokens.viewer())
                        .json()
                        .path("metadata")
                        .get(0)
                        .path("status")
                        .asText())
                .isEqualTo("PUBLISHED");
    }

    @Test
    void storeFailureOnReadsAndWebhooks() {
        doThrow(new StoreException("injected", new RuntimeException()))
                .when(schemas)
                .list(any(), any(Long.class), any(Integer.class));
        assertInternal(get("/schemas", Tokens.viewer()));
        doThrow(new IllegalStateException("injected")).when(webhooks).insert(any());
        assertInternal(postJson(
                "/webhooks",
                Tokens.admin(),
                "{\"targetUrl\":\"https://x.example.org/h\",\"events\":[\"SchemaPublished\"]}"));
    }

    @Test
    void webhookStoreFailureDoesNotChangeTheAnswer() {
        doThrow(new StoreException("injected", new RuntimeException()))
                .when(webhooks)
                .findAll();
        assertThat(createResource("DataOne", "Data").status()).isEqualTo(201);
    }
}

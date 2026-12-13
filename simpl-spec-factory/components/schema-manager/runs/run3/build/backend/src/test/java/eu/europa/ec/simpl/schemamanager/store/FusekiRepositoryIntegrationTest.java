package eu.europa.ec.simpl.schemamanager.store;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.europa.ec.simpl.schemamanager.domain.ProblemException;
import eu.europa.ec.simpl.schemamanager.domain.Schema;
import eu.europa.ec.simpl.schemamanager.domain.SchemaEventType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaKey;
import eu.europa.ec.simpl.schemamanager.domain.SchemaStatus;
import eu.europa.ec.simpl.schemamanager.domain.SchemaType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaVersion;
import eu.europa.ec.simpl.schemamanager.domain.StoreUnavailableException;
import eu.europa.ec.simpl.schemamanager.domain.Webhook;
import eu.europa.ec.simpl.schemamanager.support.FusekiStore;
import eu.europa.ec.simpl.schemamanager.support.TestProperties;
import java.io.StringReader;
import java.time.Instant;
import java.util.List;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The store layer against a real Fuseki: SPARQL, escaping, conditional updates and failure mapping. */
class FusekiRepositoryIntegrationTest {

    private StoreClient store;
    private FusekiSchemaRepository schemas;
    private FusekiWebhookRepository webhooks;

    @BeforeEach
    void setUp() {
        FusekiStore.clear();
        store = new StoreClient(TestProperties.with("http://127.0.0.1:1", FusekiStore.datasetUrl(), 10, false));
        schemas = new FusekiSchemaRepository(store);
        webhooks = new FusekiWebhookRepository(store);
    }

    private static Model model(String ttl) {
        Model model = ModelFactory.createDefaultModel();
        model.read(new StringReader(ttl), null, "TURTLE");
        return model;
    }

    private static Schema draft(String name, String resourceType) {
        return new Schema(
                name,
                SchemaType.RESOURCE,
                resourceType,
                "Title with \"quotes\" and \\ backslash\nand a newline",
                "Description <b>",
                null,
                1,
                null,
                Instant.parse("2026-12-13T10:00:00Z"),
                Instant.parse("2026-12-13T10:00:00Z"));
    }

    @Test
    void schemaRoundTripWithEscapingAndPrefixes() {
        Model content = model("@prefix ex: <urn:ex#> .\n@prefix q: <urn:q#> .\n"
                + "ex:a ex:b \"text with \\\"quotes\\\" and ''' and \\\\\" ; ex:c _:blank . _:blank ex:d q:e .");
        Schema stored = schemas.create(draft("RoundTrip", "Data"), "first", content, Instant.now());
        assertThat(stored.status()).isEqualTo(SchemaStatus.PUBLISHED);
        Schema found = schemas.find(stored.key()).orElseThrow();
        assertThat(found.title()).isEqualTo(draft("RoundTrip", "Data").title());
        SchemaVersion version = schemas.findVersion(stored.key(), "1").orElseThrow();
        Model back = schemas.content(version);
        assertThat(back.isIsomorphicWith(content)).isTrue();
        assertThat(back.getNsPrefixURI("q")).isEqualTo("urn:q#");
        assertThat(schemas.findVersion(stored.key(), "2")).isEmpty();
        assertThat(schemas.findVersion(stored.key(), "1' } ; DROP ALL ; #")).isEmpty();
        assertThat(schemas.find(new SchemaKey("RoundTrip", SchemaType.SEARCH))).isEmpty();
    }

    @Test
    void conditionalWrites() {
        Model content = model("<urn:a> <urn:b> <urn:c> .");
        Schema first = schemas.create(draft("First", "Data"), "c", content, Instant.now());
        Schema second = schemas.create(draft("Second", "DATA"), "c", content, Instant.now());
        assertThat(first.status()).isEqualTo(SchemaStatus.PUBLISHED);
        assertThat(second.status()).isEqualTo(SchemaStatus.REVOKED);
        assertThat(schemas.isPublishedInScope(first.scope(), null)).isTrue();
        assertThat(schemas.isPublishedInScope(first.scope(), first.key())).isFalse();
        assertThatThrownBy(() -> schemas.create(draft("First", "Application"), "c", content, Instant.now()))
                .isInstanceOf(ProblemException.class);
        Schema v2 = schemas.addVersion(first, 2, "second", content, Instant.now());
        assertThat(v2.latestVersion()).isEqualTo(2);
        assertThatThrownBy(() -> schemas.addVersion(first, 2, "stale", content, Instant.now()))
                .isInstanceOf(ProblemException.class);
        schemas.revoke(first.key(), Instant.now());
        assertThatThrownBy(() -> schemas.revoke(first.key(), Instant.now())).isInstanceOf(ProblemException.class);
        assertThat(schemas.list(SchemaType.RESOURCE, SchemaStatus.REVOKED, "data", 1, 10)
                        .total())
                .isEqualTo(2);
        assertThat(schemas.list(SchemaType.RESOURCE, null, null, 2, 1).items())
                .extracting(Schema::name)
                .containsExactly("Second");
        assertThat(schemas.listVersions(first.key(), 1, 10).items()).hasSize(2);
    }

    @Test
    void webhookLifecycle() {
        Webhook webhook = new Webhook(
                "0b7d4b0e-1c2a-4c55-9f0e-6a1d2f3e4a99",
                "http://x.example/hook?a=1&b=\"2\"",
                List.of(SchemaEventType.SchemaPublished, SchemaEventType.SchemaRevoked),
                0);
        assertThat(webhooks.create(webhook, Instant.now())).isTrue();
        assertThat(webhooks.create(webhook, Instant.now())).isFalse();
        assertThat(webhooks.findAll()).containsExactly(webhook);
        assertThat(webhooks.recordFailure(webhook.webhookId())).isEqualTo(1);
        assertThat(webhooks.recordFailure(webhook.webhookId())).isEqualTo(2);
        assertThat(webhooks.find(webhook.webhookId()).orElseThrow().failureCount())
                .isEqualTo(2);
        webhooks.recordSuccess(webhook.webhookId());
        assertThat(webhooks.find(webhook.webhookId()).orElseThrow().failureCount())
                .isZero();
        assertThat(webhooks.delete(webhook.webhookId())).isTrue();
        assertThat(webhooks.delete(webhook.webhookId())).isFalse();
        assertThat(webhooks.findAll()).isEmpty();
    }

    @Test
    void unreachableStoreRaisesStoreUnavailable() {
        StoreClient down =
                new StoreClient(TestProperties.with("http://127.0.0.1:1", "http://127.0.0.1:1/schemas", 10, false));
        assertThat(down.isAvailable()).isFalse();
        assertThat(store.isAvailable()).isTrue();
        FusekiSchemaRepository broken = new FusekiSchemaRepository(down);
        assertThatThrownBy(() -> broken.find(new SchemaKey("X", SchemaType.RESOURCE)))
                .isInstanceOf(StoreUnavailableException.class);
        assertThatThrownBy(() -> new FusekiWebhookRepository(down).findAll())
                .isInstanceOf(StoreUnavailableException.class);
    }
}

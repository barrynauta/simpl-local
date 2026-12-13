package eu.europa.ec.simpl.schemamanager.store;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.schemamanager.domain.SchemaKey;
import eu.europa.ec.simpl.schemamanager.domain.SchemaType;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.UUID;
import org.apache.jena.query.ParameterizedSparqlString;
import org.apache.jena.update.UpdateFactory;
import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.health.Status;

/** The store being down (the api_store_down variant of the stack) gives StoreException, never a hang. */
class StoreFailureTest {

    private final FusekiClient client = new FusekiClient(
            "http://127.0.0.1:9/schemas/",
            HttpClient.newBuilder().connectTimeout(Duration.ofMillis(500)).build(),
            Duration.ofSeconds(1));

    @Test
    void everyCallFailsWithStoreException() {
        assertThatThrownBy(() -> client.select(new ParameterizedSparqlString("SELECT * { ?s ?p ?o }")))
                .isInstanceOf(StoreException.class);
        assertThatThrownBy(() -> client.construct(new ParameterizedSparqlString("CONSTRUCT { ?s ?p ?o } { ?s ?p ?o }")))
                .isInstanceOf(StoreException.class);
        assertThatThrownBy(() -> client.update(UpdateFactory.create("DROP ALL")))
                .isInstanceOf(StoreException.class);
        FusekiSchemaRepository schemas = new FusekiSchemaRepository(client, new ObjectMapper());
        assertThat(schemas.isAvailable()).isFalse();
        assertThatThrownBy(() -> schemas.find(new SchemaKey("DataOne", SchemaType.RESOURCE)))
                .isInstanceOf(StoreException.class);
        assertThatThrownBy(() -> new FusekiWebhookRepository(client).find(UUID.randomUUID()))
                .isInstanceOf(StoreException.class);
        assertThat(new FusekiHealthIndicator(schemas).health().getStatus()).isEqualTo(Status.DOWN);
    }

    @Test
    void healthIndicatorContainsUnexpectedErrors() {
        SchemaRepository broken = org.mockito.Mockito.mock(SchemaRepository.class);
        org.mockito.Mockito.when(broken.isAvailable()).thenThrow(new IllegalStateException("x"));
        assertThat(new FusekiHealthIndicator(broken).health().getStatus()).isEqualTo(Status.DOWN);
        SchemaRepository fine = org.mockito.Mockito.mock(SchemaRepository.class);
        org.mockito.Mockito.when(fine.isAvailable()).thenReturn(true);
        assertThat(new FusekiHealthIndicator(fine).health().getStatus()).isEqualTo(Status.UP);
    }
}

package eu.europa.ec.simpl.schemamanager.notification;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.schemamanager.config.SchemaManagerProperties;
import eu.europa.ec.simpl.schemamanager.domain.Schema;
import eu.europa.ec.simpl.schemamanager.domain.SchemaStatus;
import eu.europa.ec.simpl.schemamanager.domain.SchemaType;
import eu.europa.ec.simpl.schemamanager.support.StubServer;
import eu.europa.ec.simpl.schemamanager.support.TestProperties;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class EmailProviderNotifierTest {

    private static final String P1 = "11111111-1111-4111-8111-111111111111";
    private static final String P2 = "22222222-2222-4222-8222-222222222222";
    private static final String P3 = "33333333-3333-4333-8333-333333333333";
    private final StubServer stub = new StubServer();
    private final ObjectMapper json = new ObjectMapper();
    private final SimpleMeterRegistry metrics = new SimpleMeterRegistry();

    @BeforeEach
    void participants() {
        // Two pages of two (participant page size 2 in the test settings).
        stub.on(
                "GET",
                "/idp/tier1/v2/participants",
                StubServer.Answer.json(
                        200,
                        "{\"items\":[{\"id\":\"" + P1 + "\",\"contactEmail\":\"one@simpl.local\"},{\"id\":\"" + P2
                                + "\",\"contactEmail\":\"not-an-email\"},{\"id\":\"" + P3
                                + "\",\"contactEmail\":\"three@simpl.local\"}],\"next\":null,\"total\":3}"));
        stub.on(
                "GET",
                "/authp/tier1/v2/participants/" + P1 + "/identityAttributes",
                StubServer.Answer.json(200, "[{\"code\":\"APP_PROVIDER\",\"enabled\":true}]"));
        stub.on(
                "GET",
                "/authp/tier1/v2/participants/" + P2 + "/identityAttributes",
                StubServer.Answer.json(200, "[{\"code\":\"DATA_PROVIDER\",\"enabled\":true}]"));
        stub.on(
                "GET",
                "/authp/tier1/v2/participants/" + P3 + "/identityAttributes",
                StubServer.Answer.json(200, "[{\"code\":\"INFRA_PROVIDER\",\"enabled\":false}]"));
        stub.on("POST", "/notify/", StubServer.Answer.json(200, "{}"));
    }

    @AfterEach
    void stop() {
        stub.close();
    }

    private EmailProviderNotifier notifier(boolean enabled) {
        SchemaManagerProperties properties = TestProperties.with(stub.baseUrl(), "http://x/schemas", 10, enabled);
        RestClient.Builder builder = RestClient.builder();
        return new EmailProviderNotifier(
                new ProviderDirectory(properties, builder),
                new AppriseMailer(properties, builder, json),
                Runnable::run,
                properties,
                metrics);
    }

    private static Schema schema(SchemaType type, SchemaStatus status) {
        return new Schema(
                "Name",
                type,
                type == SchemaType.SEARCH ? null : "Data",
                "Title",
                "Desc",
                status,
                2,
                "Changed",
                Instant.EPOCH,
                Instant.EPOCH);
    }

    private List<JsonNode> mails() {
        return stub.requests("POST", "/notify/").stream()
                .map(r -> {
                    try {
                        return json.readTree(r.body());
                    } catch (Exception e) {
                        throw new IllegalStateException(e);
                    }
                })
                .toList();
    }

    @Test
    void sendsToEnabledProvidersWithAValidAddressOnly() {
        notifier(true).versionCreated(schema(SchemaType.RESOURCE, SchemaStatus.PUBLISHED), Instant.EPOCH);
        List<JsonNode> mails = mails();
        assertThat(mails).hasSize(1);
        assertThat(mails.get(0).get("urls").asText()).isEqualTo("mailto://mail:1025?to=one%40simpl.local");
        assertThat(mails.get(0).get("title").asText()).isEqualTo(ProviderEmail.SUBJECT_VERSION);
        assertThat(mails.get(0).get("body").asText())
                .contains("Name: Name")
                .contains("Version: 2")
                .contains("Changelog: Changed")
                .contains("Resource Type: Data")
                .contains("Follow-up actions: Follow up.");
        assertThat(stub.requests("GET", "/idp/tier1/v2/participants").get(0).query())
                .contains("page=0")
                .contains("pageSize=2");
        assertThat(metrics.get("schema_manager_provider_emails")
                        .tag("subject", ProviderEmail.SUBJECT_VERSION)
                        .tag("outcome", "success")
                        .counter()
                        .count())
                .isEqualTo(1);
    }

    @Test
    void createdAsRevokedSendsPublishedAndRevoked() {
        notifier(true).schemaCreated(schema(SchemaType.RESOURCE, SchemaStatus.REVOKED), Instant.EPOCH);
        assertThat(mails())
                .extracting(m -> m.get("title").asText())
                .containsExactly(ProviderEmail.SUBJECT_PUBLISHED, ProviderEmail.SUBJECT_REVOKED);
        notifier(true).schemaRevoked(schema(SchemaType.RESOURCE, SchemaStatus.REVOKED), Instant.EPOCH);
        assertThat(mails().get(2).get("body").asText()).contains("Name: Name").contains("Event occurrence date");
    }

    @Test
    void searchSchemasAndDisabledNotificationSendNothing() {
        notifier(true).schemaCreated(schema(SchemaType.SEARCH, SchemaStatus.PUBLISHED), Instant.EPOCH);
        notifier(false).schemaCreated(schema(SchemaType.RESOURCE, SchemaStatus.PUBLISHED), Instant.EPOCH);
        assertThat(mails()).isEmpty();
    }

    @Test
    void failuresAreCountedAndDoNotEscape() {
        stub.on("POST", "/notify/", StubServer.Answer.json(400, "{\"error\":\"bad\"}"));
        notifier(true).schemaCreated(schema(SchemaType.RESOURCE, SchemaStatus.PUBLISHED), Instant.EPOCH);
        stub.on("GET", "/idp/tier1/v2/participants", StubServer.Answer.json(500, "{}"));
        notifier(true).schemaRevoked(schema(SchemaType.RESOURCE, SchemaStatus.REVOKED), Instant.EPOCH);
        assertThat(metrics.get("schema_manager_provider_emails")
                        .tag("subject", ProviderEmail.SUBJECT_PUBLISHED)
                        .tag("outcome", "failure")
                        .counter()
                        .count())
                .isEqualTo(1);
        assertThat(metrics.get("schema_manager_provider_emails")
                        .tag("subject", ProviderEmail.SUBJECT_REVOKED)
                        .tag("outcome", "failure")
                        .counter()
                        .count())
                .isEqualTo(1);
    }
}

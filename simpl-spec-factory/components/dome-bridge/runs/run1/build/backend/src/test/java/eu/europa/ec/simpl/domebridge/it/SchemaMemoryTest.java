package eu.europa.ec.simpl.domebridge.it;

import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.domebridge.application.SchemaService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;

/** A Bridge that starts while the Schema Manager holds no schema (E7), with other quick-search attributes (E8). */
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
@TestPropertySource(properties = "dome.quick-search-attributes=name,productSpecification.name")
class SchemaMemoryTest extends BridgeTest {

    @Autowired
    private SchemaService schemas;

    /** The next Bridge must start while the Schema Manager holds nothing. */
    @BeforeAll
    @AfterAll
    static void emptySchemaManager() {
        SCHEMAS.resetAll();
    }

    @AfterEach
    void emptySchemaManagerAgain() {
        SCHEMAS.resetAll();
    }

    @Test
    @DisplayName("DOME-6/AC27, DOME-15/AC14, DOME-16/AC6: without a schema in memory or in the Schema Manager: 502")
    void noSchema() {
        jdbc.sql("INSERT INTO discovery_configuration VALUES (1, 'sandbox', 1, '1.0', now(), 'fm1')")
                .update();
        jdbc.sql("INSERT INTO onboarding (state, version, environment, display_name, contact_email, updated_at,"
                        + " credential_secret_name, publication_schema_version)"
                        + " VALUES ('CONNECTED', 3, 'sandbox', 'a', 'a@b.example', now(), 'credentials', '1.0')")
                .update();
        jdbc.sql("INSERT INTO offering (ai_service_id, ai_service_version, state, environment, dome_offering_id,"
                        + " updated_at) VALUES ('svc-1', '1.0', 'PUBLISHED', 'sandbox', 'po-001', now())")
                .update();
        schemaFault("\"status\":503");

        search("{\"text\":\"translation\"}").isProblem(502, "schemaNotLoaded");
        align("svc-1", "1.1").isProblem(502, "schemaNotLoaded");
        assertThat(offering("svc-1").text("state")).isEqualTo("PUBLISHED");
        publish("svc-2", "1.0").isProblem(502, "schemaNotLoaded");
        offering("svc-2").isProblem(404, "notFound");
        assertThat(domeCalls("GET", ".*")).isZero();
        assertThat(domeCalls("POST", ".*")).isZero();

        clearFaults();
        search("{\"text\":\"translation\"}").isProblem(502, "schemaNotLoaded");
        seedSchema(
                "{\"type\":\"DOME_SEARCH\",\"version\":\"1.0\",\"fields\":[{\"name\":\"name\",\"type\":\"string\"}]}");
        search("{\"text\":\"translation\"}").is(200);
        assertThat(domeRequests("GET", OFFERINGS)
                        .getFirst()
                        .queryParameter("qFields")
                        .firstValue())
                .isEqualTo("name,productSpecification.name");
    }

    @Test
    @DisplayName("DOME-3/AC5, DOME-6/AC21: the configured quick-search attributes")
    void quickSearchAttributes() {
        enableDiscovery();
        assertThat(fm("GET", "/discoveryConfiguration", null)
                        .body()
                        .path("quickSearchAttributes")
                        .valueStream()
                        .map(a -> a.stringValue()))
                .containsExactly("name", "productSpecification.name");
    }

    @Test
    @DisplayName("DOME-15/AC3, DOME-16/AC14: a field the publication schema lists and the description lacks is named")
    void mappingFails() {
        connected();
        published("svc-1");
        seedSchema(
                "{\"type\":\"DOME_PUBLICATION\",\"version\":\"2.0\",\"fields\":[{\"name\":\"name\",\"type\":\"string\"},"
                        + "{\"name\":\"provider\",\"type\":\"string\"}]}");
        schemas.checkVersions();
        int creates = domeCalls("POST", OFFERINGS);

        Answer refused = publish("svc-2", "1.0").isProblem(422, "mappingFailed");
        assertThat(refused.invalidParams()).containsExactly("provider");
        assertThat(align("svc-1", "1.1").isProblem(422, "mappingFailed").invalidParams())
                .containsExactly("provider");
        assertThat(offering("svc-1").text("state")).isEqualTo("PUBLISHED");
        assertThat(domeCalls("POST", OFFERINGS)).isEqualTo(creates);
    }
}

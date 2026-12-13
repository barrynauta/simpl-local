package eu.europa.ec.simpl.schemamanager.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import eu.europa.ec.simpl.schemamanager.support.ApiTestBase;
import eu.europa.ec.simpl.schemamanager.support.Fixtures;
import eu.europa.ec.simpl.schemamanager.support.Tokens;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFDataMgr;
import org.junit.jupiter.api.Test;

/** The main flow of the smoke test: create, new version, list, read, revoke (D3, D7, D9, D16, D17, D21, D30). */
class SchemaLifecycleApiTest extends ApiTestBase {

    @Test
    void createVersionListReadRevoke() {
        Response created = createResource("DataOffering", "Data");
        assertThat(created.status()).as(created.body()).isEqualTo(201);
        assertThat(created.header("Location")).isEqualTo(base() + "/schemas/DataOffering/1");
        assertThat(created.json().path("schemaName").asText()).isEqualTo("DataOffering");
        assertThat(created.json().path("schemaVersion").asText()).isEqualTo("1");
        assertThat(created.json().path("validationWarnings").isArray()).isTrue();

        Response version = newVersion("DataOffering", null, Fixtures.offering("Data"), "Second version");
        assertThat(version.status()).as(version.body()).isEqualTo(201);
        assertThat(version.header("Location")).isEqualTo(base() + "/schemas/DataOffering/2");
        JsonNode v = version.json();
        assertThat(v.path("version").asText()).isEqualTo("2");
        assertThat(v.path("status").asText()).isEqualTo("PUBLISHED");
        assertThat(v.path("resourceType").asText()).isEqualTo("Data");
        assertThat(v.path("changelog").asText()).isEqualTo("Second version");

        Response list = get("/schemas", Tokens.viewer());
        assertThat(list.status()).as(list.body()).isEqualTo(200);
        JsonNode page = list.json();
        assertThat(page.path("total").asLong()).isEqualTo(1);
        assertThat(page.path("page").asLong()).isEqualTo(1);
        assertThat(page.path("pageSize").asLong()).isEqualTo(20);
        assertThat(page.path("totalPages").asLong()).isEqualTo(1);
        assertThat(page.has("next")).isTrue();
        assertThat(page.path("next").isNull()).isTrue();
        JsonNode item = page.path("metadata").get(0);
        assertThat(item.path("name").asText()).isEqualTo("DataOffering");
        assertThat(item.path("version").asText()).isEqualTo("2");
        assertThat(item.path("changelog").asText()).isEqualTo("Second version");
        assertThat(item.path("status").asText()).isEqualTo("PUBLISHED");
        assertThat(item.path("schemaType").asText()).isEqualTo("RESOURCE");

        Response latest = get("/schemas/DataOffering", Tokens.viewer());
        assertThat(latest.status()).isEqualTo(200);
        assertThat(latest.header("Content-Type")).startsWith("text/turtle");
        assertThat(latest.header("Location")).isEqualTo(base() + "/schemas/DataOffering/2");
        assertThat(isomorphic(latest.body(), Fixtures.text("data-offering.ttl")))
                .isTrue();
        assertThat(latest.body()).contains("@prefix sh:");

        Response first = get("/schemas/DataOffering/1", Tokens.viewer());
        assertThat(first.status()).isEqualTo(200);
        assertThat(isomorphic(first.body(), Fixtures.text("data-offering.ttl"))).isTrue();

        Response versions = get("/schemas/DataOffering/versions", Tokens.viewer());
        assertThat(versions.status()).as(versions.body()).isEqualTo(200);
        assertThat(versions.json().path("metadata")).hasSize(2);
        assertThat(versions.json().path("metadata").get(0).path("version").asText())
                .isEqualTo("1");
        assertThat(versions.json().path("metadata").get(0).path("changelog").asText())
                .isEqualTo("Initial version.");
        assertThat(versions.json().path("metadata").get(0).has("status")).isFalse();

        Response revoked = revoke("DataOffering", null);
        assertThat(revoked.status()).as(revoked.body()).isEqualTo(200);
        assertThat(revoked.json().path("status").asText()).isEqualTo("REVOKED");
        assertThat(revoked.json().path("latestVersion").asText()).isEqualTo("2");

        Response again = revoke("DataOffering", null);
        assertThat(again.status()).isEqualTo(409);
        assertThat(again.json().path("detail").asText()).isEqualTo("Schema is already in status REVOKED");

        Response stillReadable = get("/schemas/DataOffering/1", Tokens.viewer());
        assertThat(stillReadable.status()).isEqualTo(200);
    }

    private static boolean isomorphic(String a, String b) {
        Model left = ModelFactory.createDefaultModel();
        RDFDataMgr.read(left, new ByteArrayInputStream(a.getBytes(StandardCharsets.UTF_8)), Lang.TURTLE);
        Model right = ModelFactory.createDefaultModel();
        RDFDataMgr.read(right, new ByteArrayInputStream(b.getBytes(StandardCharsets.UTF_8)), Lang.TURTLE);
        return left.isIsomorphicWith(right);
    }
}

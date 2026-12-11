package eu.europa.ec.simpl.schemamanager.api;

import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.schemamanager.support.ApiTestBase;
import eu.europa.ec.simpl.schemamanager.support.Tokens;
import java.net.http.HttpRequest;
import org.junit.jupiter.api.Test;

/** PATCH /schemas/{schemaName}: D9, D10, D47, D55. */
class PatchApiTest extends ApiTestBase {

    @Test
    void onlyRevokedIsAccepted() {
        createResource("DataOne", "Data");
        assertThat(patchJson("/schemas/DataOne", Tokens.admin(), "{\"status\":\"PUBLISHED\"}")
                        .status())
                .isEqualTo(400);
        assertThat(patchJson("/schemas/DataOne", Tokens.admin(), "{\"status\":\"revoked\"}")
                        .status())
                .isEqualTo(400);
        assertThat(patchJson("/schemas/DataOne", Tokens.admin(), "{}").status()).isEqualTo(400);
        assertThat(patchJson("/schemas/DataOne", Tokens.admin(), "{\"status\":1}")
                        .status())
                .isEqualTo(400);
        assertThat(patchJson("/schemas/DataOne", Tokens.admin(), "[]").status()).isEqualTo(400);
        assertThat(patchJson("/schemas/DataOne", Tokens.admin(), "{not json").status())
                .isEqualTo(400);
        assertThat(patchJson("/schemas/DataOne", Tokens.admin(), "").status()).isEqualTo(400);
        Response text = send(request("/schemas/DataOne", Tokens.admin())
                .header("Content-Type", "text/plain")
                .method("PATCH", HttpRequest.BodyPublishers.ofString("REVOKED")));
        assertThat(text.status()).isEqualTo(415);
        Response extra = patchJson(
                "/schemas/DataOne?resourceType=Application",
                Tokens.admin(),
                "{\"status\":\"REVOKED\",\"title\":\"ignored\"}");
        assertThat(extra.status()).as(extra.body()).isEqualTo(200);
        assertThat(extra.json().path("title").asText()).isEqualTo("DataOne title");
        assertThat(extra.json().path("schemaType").asText()).isEqualTo("RESOURCE");
        assertThat(extra.json().path("resourceType").asText()).isEqualTo("Data");
    }

    @Test
    void missingSchemaAndPatternChecks() {
        Response missing = patchJson("/schemas/Missing", Tokens.admin(), "{\"status\":\"REVOKED\"}");
        assertThat(missing.status()).isEqualTo(404);
        assertThat(missing.json().path("type").asText()).isEqualTo("urn:problem-type:simpl:notFound");
        assertThat(patchJson("/schemas/missing", Tokens.admin(), "{\"status\":\"REVOKED\"}")
                        .status())
                .isEqualTo(400);
        assertThat(patchJson("/schemas/Missing", Tokens.admin(), "{\"status\":\"PUBLISHED\"}")
                        .status())
                .isEqualTo(400);
        assertThat(patchJson("/schemas/Missing?schemaType=X", Tokens.admin(), "{\"status\":\"REVOKED\"}")
                        .status())
                .isEqualTo(400);
    }
}

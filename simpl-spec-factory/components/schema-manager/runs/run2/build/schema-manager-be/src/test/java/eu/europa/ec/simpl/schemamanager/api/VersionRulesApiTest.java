package eu.europa.ec.simpl.schemamanager.api;

import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.schemamanager.support.ApiTestBase;
import eu.europa.ec.simpl.schemamanager.support.Fixtures;
import eu.europa.ec.simpl.schemamanager.support.Multipart;
import eu.europa.ec.simpl.schemamanager.support.Tokens;
import org.junit.jupiter.api.Test;

/** POST /schemas/{schemaName}/versions: D11, D12, D14, D55. */
class VersionRulesApiTest extends ApiTestBase {

    @Test
    void newVersionOfARevokedSchemaRepublishesItWhenNoOtherIsPublished() {
        createResource("DataOne", "Data");
        revoke("DataOne", null);
        Response version = newVersion("DataOne", null, Fixtures.offering("Data"), "Fix");
        assertThat(version.status()).as(version.body()).isEqualTo(201);
        assertThat(version.json().path("status").asText()).isEqualTo("PUBLISHED");
    }

    @Test
    void newVersionOfARevokedSchemaStaysRevokedWhenAnotherIsPublished() {
        createResource("DataOne", "Data");
        createResource("DataTwo", "Data");
        Response version = newVersion("DataTwo", "RESOURCE", Fixtures.offering("Data"), "Fix");
        assertThat(version.status()).as(version.body()).isEqualTo(201);
        assertThat(version.json().path("status").asText()).isEqualTo("REVOKED");
        assertThat(version.json().path("version").asText()).isEqualTo("2");
    }

    @Test
    void searchVersionRules() {
        createSearch("SearchOne");
        revoke("SearchOne", "schemaType=SEARCH");
        createSearch("SearchTwo");
        Response conflict = newVersion("SearchOne", "SEARCH", Fixtures.bytes("search.ttl"), "Fix");
        assertThat(conflict.status()).isEqualTo(409);
        assertThat(conflict.json().path("detail").asText())
                .isEqualTo("There exists already another published search schema.");
        Response published = newVersion("SearchTwo", "SEARCH", Fixtures.bytes("search.ttl"), "Fix");
        assertThat(published.status()).as(published.body()).isEqualTo(201);
        assertThat(published.json().path("status").asText()).isEqualTo("PUBLISHED");
        assertThat(published.json().has("resourceType")).isFalse();
        Response withType = postMultipart(
                "/schemas/SearchTwo/versions",
                Tokens.admin(),
                new Multipart()
                        .field("changelog", "c")
                        .field("schemaType", "SEARCH")
                        .field("resourceType", "Data")
                        .file("schemaFile", "s.ttl", "text/turtle", Fixtures.bytes("search.ttl")));
        assertThat(withType.status()).isEqualTo(400);
        assertThat(withType.json().path("detail").asText())
                .isEqualTo("Form field 'resourceType' is not allowed when 'schemaType' is SEARCH.");
    }

    @Test
    void resourceTypeOfTheRequestIsIgnoredForResource() {
        createResource("DataOne", "Data");
        Response version = postMultipart(
                "/schemas/DataOne/versions",
                Tokens.admin(),
                new Multipart()
                        .field("changelog", "c")
                        .field("resourceType", "Application")
                        .file("schemaFile", "d.ttl", "text/turtle", Fixtures.offering("Data")));
        assertThat(version.status()).as(version.body()).isEqualTo(201);
        Response wrongFile = newVersion("DataOne", null, Fixtures.offering("Application"), "Other type");
        assertThat(wrongFile.status()).isEqualTo(400);
        assertThat(wrongFile.json().path("detail").asText()).startsWith("Default Properties Error: ");
    }

    @Test
    void missingSchemaIs404WithSimplType() {
        Response response = newVersion("Missing", null, Fixtures.offering("Data"), "c");
        assertThat(response.status()).isEqualTo(404);
        assertThat(response.json().path("type").asText()).isEqualTo("urn:problem-type:simpl:notFound");
        assertThat(response.json().path("title").asText()).isEqualTo("Resource Not Found");
        assertThat(response.json().path("detail").asText()).isEqualTo("Schema with name 'Missing' was not found");
        Response wrongType = newVersion("Missing", "SEARCH", Fixtures.bytes("search.ttl"), "c");
        assertThat(wrongType.status()).isEqualTo(404);
    }

    @Test
    void requestChecks() {
        createResource("DataOne", "Data");
        Response noChangelog = postMultipart(
                "/schemas/DataOne/versions",
                Tokens.admin(),
                new Multipart().file("schemaFile", "d.ttl", "text/turtle", Fixtures.offering("Data")));
        assertThat(noChangelog.status()).isEqualTo(400);
        assertThat(noChangelog.json().path("detail").asText()).isEqualTo("Form field 'changelog' is required.");
        Response noFile =
                postMultipart("/schemas/DataOne/versions", Tokens.admin(), new Multipart().field("changelog", "c"));
        assertThat(noFile.status()).isEqualTo(400);
        Response badName = newVersion("data_one", null, Fixtures.offering("Data"), "c");
        assertThat(badName.status()).isEqualTo(400);
        assertThat(badName.json().path("detail").asText())
                .isEqualTo(
                        "Path parameter schemaName must contain only alphanumeric characters and follow PascalCase.");
        Response wrongExtension = postMultipart(
                "/schemas/DataOne/versions",
                Tokens.admin(),
                new Multipart()
                        .field("changelog", "c")
                        .file("schemaFile", "d.txt", "text/plain", Fixtures.offering("Data")));
        assertThat(wrongExtension.status()).isEqualTo(400);
        assertThat(wrongExtension.json().path("detail").asText()).isEqualTo("Invalid file extension.");
        Response syntax = newVersion("DataOne", null, Fixtures.bytes("syntax-error.ttl"), "c");
        assertThat(syntax.status()).isEqualTo(400);
        assertThat(syntax.json().path("detail").asText()).startsWith("Syntax Error: ");
        Response notMultipart = postJson("/schemas/DataOne/versions", Tokens.admin(), "{}");
        assertThat(notMultipart.status()).isEqualTo(415);
    }
}

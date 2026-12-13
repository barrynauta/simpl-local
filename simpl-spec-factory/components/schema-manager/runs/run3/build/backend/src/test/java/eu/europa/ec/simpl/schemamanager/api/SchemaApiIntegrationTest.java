package eu.europa.ec.simpl.schemamanager.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import eu.europa.ec.simpl.schemamanager.support.Fixtures;
import eu.europa.ec.simpl.schemamanager.support.IntegrationTestBase;
import eu.europa.ec.simpl.schemamanager.support.StubServer;
import java.io.StringReader;
import java.time.Duration;
import java.util.List;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

class SchemaApiIntegrationTest extends IntegrationTestBase {

    private static final String REVOKE = "{\"status\":\"REVOKED\"}";

    private String createData(String name) throws Exception {
        mvc.perform(createRequest(name, null, "Data", ttl(Fixtures.resource("Data", "v1")))
                        .with(admin()))
                .andExpect(status().isCreated());
        return name;
    }

    @Test
    void createsResourceSchemaAsPublishedWithLocationAndWarnings() throws Exception {
        String name = uniqueName("Create");
        mvc.perform(createRequest(name, "RESOURCE", "Data", ttl(Fixtures.resource("Data", "x")))
                        .with(admin()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/schemas/" + name + "/1"))
                .andExpect(jsonPath("$.schemaName").value(name))
                .andExpect(jsonPath("$.schemaVersion").value("1"))
                .andExpect(jsonPath("$.validationWarnings[0].code").value("externalReferenceSkipped"));

        mvc.perform(get("/schemas").param("resourceType", "DATA").with(viewer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metadata", hasSize(1)))
                .andExpect(jsonPath("$.metadata[0].status").value("PUBLISHED"))
                .andExpect(jsonPath("$.metadata[0].resourceType").value("Data"))
                .andExpect(jsonPath("$.next").value(nullValue()));
    }

    @Test
    void secondSchemaOfSameResourceTypeIsStoredAsRevokedAndNotifiesBoth() throws Exception {
        String first = createData(uniqueName("First"));
        String second = uniqueName("Second");
        mvc.perform(createRequest(second, null, "DATA", ttl(Fixtures.resource("Data", "x")))
                        .with(admin()))
                .andExpect(status().isCreated());
        mvc.perform(get("/schemas").param("status", "REVOKED").with(viewer()))
                .andExpect(jsonPath("$.metadata", hasSize(1)))
                .andExpect(jsonPath("$.metadata[0].name").value(second));
        mvc.perform(get("/schemas").param("status", "PUBLISHED").with(viewer()))
                .andExpect(jsonPath("$.metadata[0].name").value(first));
        Awaitility.await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            List<String> titles = STUB.requests("POST", "/notify/").stream()
                    .map(StubServer.Recorded::body)
                    .filter(body -> body.contains(second))
                    .toList();
            assertThat(titles).anyMatch(body -> body.contains("SIMPL New Schema Published"));
            assertThat(titles).anyMatch(body -> body.contains("SIMPL Schema Revoked"));
        });
        // Only the Provider gets the e-mail, not the Consumer.
        assertThat(STUB.requests("POST", "/notify/")).allMatch(r -> r.body().contains("provider-one%40simpl.local"));
    }

    @Test
    void duplicateNameIsConflictEvenWhenRevoked() throws Exception {
        String name = createData(uniqueName("Dup"));
        mvc.perform(patch("/schemas/" + name)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REVOKE)
                        .with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVOKED"));
        mvc.perform(createRequest(name, null, "Application", ttl(Fixtures.resource("Application", "x")))
                        .with(admin()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:conflict"))
                .andExpect(jsonPath("$.detail").value("Schema with name '" + name + "' already exists"));
    }

    @Test
    void resourceTypeRulesOnCreate() throws Exception {
        String name = uniqueName("Rules");
        mvc.perform(createRequest(name, null, null, ttl(Fixtures.resource("Data", "x")))
                        .with(admin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:badRequest"));
        mvc.perform(createRequest(name, null, "Weather", ttl(Fixtures.resource("Data", "x")))
                        .with(admin()))
                .andExpect(status().isBadRequest());
        mvc.perform(createRequest(name, "SEARCH", "Data", ttl(Fixtures.search()))
                        .with(admin()))
                .andExpect(status().isBadRequest());
        mvc.perform(createRequest(name, "OTHER", "Data", ttl(Fixtures.resource("Data", "x")))
                        .with(admin()))
                .andExpect(status().isBadRequest());
        mvc.perform(createRequest("lowercase", null, "Data", ttl(Fixtures.resource("Data", "x")))
                        .with(admin()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void uploadChecksInDecidedOrder() throws Exception {
        String name = uniqueName("Upload");
        mvc.perform(createRequest(name, null, "Data", ttl("schema.txt", Fixtures.resource("Data", "x")))
                        .with(admin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid file extension."));
        byte[] png = new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0d, 0x0a, 0x1a, 0x0a, 0, 0, 0, 0x0d, 'I', 'H', 'D', 'R'};
        mvc.perform(createRequest(name, null, "Data", new MockMultipartFile("schemaFile", "a.ttl", "image/png", png))
                        .with(admin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", startsWith("Media type check error: ")));
        mvc.perform(createRequest(name, null, "Data", ttl("@prefix x: <urn:x#> . x:a x:b ."))
                        .with(admin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", startsWith("Syntax Error: ")))
                .andExpect(jsonPath("$.issues[0].code").exists());
        mvc.perform(createRequest(name, null, "Data", ttl(Fixtures.resource("Application", "x")))
                        .with(admin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", startsWith("Default Properties Error: ")));
        String unknownLocal = "@prefix voc: <https://authority.example/vocabulary-manager/content/Unknown#> .\n"
                + Fixtures.resource("Data", "x")
                + "\nvoc:a voc:b voc:c .\n";
        mvc.perform(createRequest(name, null, "Data", ttl(unknownLocal)).with(admin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", startsWith("Semantic Validation Error: ")))
                .andExpect(jsonPath("$.issues[0].code").value("localReferenceUnavailable"));
        mvc.perform(get("/schemas").with(viewer()))
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void newVersionLifecycleAndReads() throws Exception {
        String name = createData(uniqueName("Versioned"));
        mvc.perform(versionRequest(name, "Second version", ttl(Fixtures.resource("Data", "v2")))
                        .with(admin()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/schemas/" + name + "/2"))
                .andExpect(jsonPath("$.version").value("2"))
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.changelog").value("Second version"));

        mvc.perform(get("/schemas/" + name + "/versions").with(viewer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.metadata[0].version").value("1"))
                .andExpect(jsonPath("$.metadata[1].changelog").value("Second version"))
                .andExpect(jsonPath("$.metadata[0].status").doesNotExist());

        String latest = mvc.perform(get("/schemas/" + name).with(viewer()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/turtle"))
                .andExpect(header().string("Location", "http://localhost/schemas/" + name + "/2"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        Model expected = ModelFactory.createDefaultModel();
        expected.read(new StringReader(Fixtures.resource("Data", "v2")), null, "TURTLE");
        Model actual = ModelFactory.createDefaultModel();
        actual.read(new StringReader(latest), null, "TURTLE");
        assertThat(actual.isIsomorphicWith(expected)).isTrue();
        assertThat(latest).contains("PREFIX simpl:").contains("PREFIX dcterms:");

        mvc.perform(get("/schemas/" + name + "/1").with(viewer()))
                .andExpect(status().isOk())
                .andExpect(header().string("Location", endsWith("/schemas/" + name + "/1")))
                .andExpect(content().string(containsString("v1")));
        mvc.perform(get("/schemas/" + name + "/01").with(viewer()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("urn:problem-type:iana:notFound"))
                .andExpect(jsonPath("$.detail").value("Schema version '01' not found for schema '" + name + "'"));
        mvc.perform(get("/schemas/" + name + "/3").with(viewer())).andExpect(status().isNotFound());
        mvc.perform(get("/schemas/Missing" + name).with(viewer()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Not Found"));
        mvc.perform(get("/schemas/" + name).param("schemaType", "SEARCH").with(viewer()))
                .andExpect(status().isNotFound());

        // Revoke, then a new version republishes (D12) and the reads still answer (D18).
        mvc.perform(patch("/schemas/" + name)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REVOKE)
                        .with(admin()))
                .andExpect(status().isOk());
        mvc.perform(get("/schemas/" + name + "/2").with(viewer())).andExpect(status().isOk());
        mvc.perform(versionRequest(name, "Third", ttl(Fixtures.resource("Data", "v3")))
                        .with(admin()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));
    }

    @Test
    void newVersionErrors() throws Exception {
        String name = createData(uniqueName("VersionErr"));
        mvc.perform(versionRequest(name, null, ttl(Fixtures.resource("Data", "x")))
                        .with(admin()))
                .andExpect(status().isBadRequest());
        mvc.perform(versionRequest("Unknown" + name, "c", ttl(Fixtures.resource("Data", "x")))
                        .with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:notFound"))
                .andExpect(jsonPath("$.title").value("Resource Not Found"));
        mvc.perform(versionRequest(name, "c", ttl(Fixtures.resource("Infrastructure", "x")))
                        .with(admin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", startsWith("Default Properties Error: ")));
        mvc.perform(versionRequest(name, "c", ttl(Fixtures.resource("Data", "x")))
                        .param("schemaType", "SEARCH")
                        .param("resourceType", "Data")
                        .with(admin()))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/schemas/" + name + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .with(admin()))
                .andExpect(status().isUnsupportedMediaType());
        mvc.perform(get("/schemas/" + name + "/versions").param("page", "5").with(viewer()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/schemas/" + name + "/versions")
                        .param("resourceType", "Application")
                        .with(viewer()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/schemas/" + name + "/versions")
                        .param("schemaType", "SEARCH")
                        .param("resourceType", "Data")
                        .with(viewer()))
                .andExpect(status().isNotFound());
    }

    @Test
    void searchSchemaIsGloballyUnique() throws Exception {
        String first = uniqueName("Search");
        mvc.perform(createRequest(first, "SEARCH", null, ttl(Fixtures.search())).with(admin()))
                .andExpect(status().isCreated());
        mvc.perform(createRequest(uniqueName("Search"), "SEARCH", null, ttl(Fixtures.search()))
                        .with(admin()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("There exists already another published search schema."));
        mvc.perform(createRequest(uniqueName("Search"), "SEARCH", null, ttl("@prefix x: <urn:x#> . x:a x:b x:c ."))
                        .with(admin()))
                .andExpect(status().isConflict());
        mvc.perform(get("/schemas")
                        .param("schemaType", "SEARCH")
                        .param("resourceType", "Data")
                        .with(viewer()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/schemas/" + first).param("schemaType", "SEARCH").with(viewer()))
                .andExpect(status().isOk());
        mvc.perform(patch("/schemas/" + first)
                        .param("schemaType", "SEARCH")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REVOKE)
                        .with(admin()))
                .andExpect(status().isOk());
        String second = uniqueName("Search");
        mvc.perform(createRequest(second, "SEARCH", null, ttl("@prefix x: <urn:x#> . x:a x:b x:c ."))
                        .with(admin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", startsWith("Syntax Error: ")));
        mvc.perform(createRequest(second, "SEARCH", null, ttl(Fixtures.search()))
                        .with(admin()))
                .andExpect(status().isCreated());
        // A new version of the revoked SEARCH schema would publish a second one: 409 (D12).
        mvc.perform(versionRequest(first, "again", ttl(Fixtures.search()))
                        .param("schemaType", "SEARCH")
                        .with(admin()))
                .andExpect(status().isConflict());
        // SEARCH schemas send no e-mail (D25).
        assertThat(STUB.requests("POST", "/notify/")).isEmpty();
    }

    @Test
    void revokeRules() throws Exception {
        String name = createData(uniqueName("Revoke"));
        mvc.perform(patch("/schemas/" + name)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PUBLISHED\"}")
                        .with(admin()))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/schemas/" + name)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":null}")
                        .with(admin()))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/schemas/" + name)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("not json")
                        .with(admin()))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/schemas/Unknown" + name)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REVOKE)
                        .with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:notFound"));
        mvc.perform(patch("/schemas/" + name)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REVOKE)
                        .with(admin()))
                .andExpect(status().isOk());
        mvc.perform(patch("/schemas/" + name)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REVOKE)
                        .with(admin()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Schema is already in status REVOKED"));
        mvc.perform(patch("/schemas/" + name)
                        .contentType(MediaType.TEXT_PLAIN)
                        .content(REVOKE)
                        .with(admin()))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void listPagingAndValidation() throws Exception {
        for (int i = 0; i < 3; i++) {
            mvc.perform(createRequest(
                                    "Page" + i + uniqueName("X"),
                                    null,
                                    "Application",
                                    ttl(Fixtures.resource("Application", "x")))
                            .with(admin()))
                    .andExpect(status().isCreated());
        }
        mvc.perform(get("/schemas").param("pageSize", "2").with(viewer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metadata", hasSize(2)))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.next", containsString("page=2")))
                .andExpect(jsonPath("$.metadata[0].name", startsWith("Page0")));
        mvc.perform(get("/schemas").param("pageSize", "2").param("page", "2").with(viewer()))
                .andExpect(jsonPath("$.metadata", hasSize(1)))
                .andExpect(jsonPath("$.next").value(nullValue()));
        mvc.perform(get("/schemas").param("page", "9").with(viewer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metadata", hasSize(0)));
        mvc.perform(get("/schemas").param("page", "0").with(viewer())).andExpect(status().isBadRequest());
        mvc.perform(get("/schemas").param("pageSize", "abc").with(viewer())).andExpect(status().isBadRequest());
        mvc.perform(get("/schemas").param("status", "DRAFT").with(viewer()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail")
                        .value("Query parameter 'status' need to have value REVOKED or PUBLISHED."));
        mvc.perform(get("/schemas").param("resourceType", "Weather").with(viewer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void securityAndProtocolErrors() throws Exception {
        mvc.perform(get("/schemas"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:unauthorized"))
                .andExpect(jsonPath("$.title").value("Invalid or expired token"));
        mvc.perform(get("/schemas").with(noRole()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:forbidden"));
        mvc.perform(createRequest(uniqueName("Viewer"), null, "Data", ttl(Fixtures.resource("Data", "x")))
                        .with(viewer()))
                .andExpect(status().isForbidden());
        mvc.perform(put("/schemas").with(admin()))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"));
        mvc.perform(get("/schemas").accept(MediaType.APPLICATION_XML).with(viewer()))
                .andExpect(status().isNotAcceptable())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
        mvc.perform(post("/schemas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .with(admin()))
                .andExpect(status().isUnsupportedMediaType());
        mvc.perform(get("/nothing-here").with(admin())).andExpect(status().isNotFound());
        // Fuzz findings: undeclared methods give 405, out-of-scope operations 404, any version text 404,
        // a page size above the limit is served at the limit.
        mvc.perform(request(HttpMethod.TRACE, "/schemas").with(admin()))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"));
        mvc.perform(request(HttpMethod.TRACE, "/webhooks/1a686f47-3460-3587-8946-03685d4b92ee")
                        .with(admin()))
                .andExpect(status().isMethodNotAllowed());
        mvc.perform(get("/vocabularies").with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:notFound"));
        mvc.perform(request(HttpMethod.TRACE, "/vocabularies").with(admin())).andExpect(status().isMethodNotAllowed());
        mvc.perform(get("/schemas/A00/qualityProfiles/active").with(admin())).andExpect(status().isNotFound());
        mvc.perform(delete("/metadataQualityProfiles/Mqp").with(admin())).andExpect(status().isNotFound());
        mvc.perform(patch("/vocabularies/Voc").with(admin())).andExpect(status().isNotFound());
        mvc.perform(get("/vocabularies/Voc/versions/1").with(admin())).andExpect(status().isNotFound());
        mvc.perform(get("/schemas/A00/9%25").with(viewer()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("urn:problem-type:iana:notFound"));
        mvc.perform(get("/schemas").param("pageSize", "9223372036854775808").with(viewer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageSize").value(1000));
        mvc.perform(get("/openapi.yaml"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/schemas/{schemaName}/versions")));
    }
}

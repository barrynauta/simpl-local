package eu.europa.ec.simpl.schemamanager.support;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * Base of the integration tests: the whole application on MockMvc, a real Fuseki in a container and one stub
 * server for the Vocabulary Manager, the Identity Provider, the Authentication Provider, Apprise and webhooks.
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class IntegrationTestBase {

    protected static final StubServer STUB = new StubServer();
    protected static final String PROVIDER_ONE = "0b7d4b0e-1c2a-4c55-9f0e-6a1d2f3e4a01";
    protected static final String CONSUMER = "0b7d4b0e-1c2a-4c55-9f0e-6a1d2f3e4a03";

    @Autowired
    protected MockMvc mvc;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("schema-manager.store.url", FusekiStore::datasetUrl);
        registry.add("schema-manager.store.username", () -> FusekiStore.USER);
        registry.add("schema-manager.store.password", () -> FusekiStore.PASSWORD);
        registry.add("schema-manager.vocabulary.base-url", () -> STUB.baseUrl() + "/v1");
        registry.add("schema-manager.security.jwk-set-uri", () -> STUB.baseUrl() + "/jwks");
        registry.add("schema-manager.notification.enabled", () -> "true");
        registry.add("schema-manager.notification.apprise-enabled", () -> "true");
        registry.add("schema-manager.notification.apprise-base-url", STUB::baseUrl);
        registry.add("schema-manager.notification.identity-provider-base-url", () -> STUB.baseUrl() + "/idp/tier1/v2");
        registry.add(
                "schema-manager.notification.authentication-provider-base-url",
                () -> STUB.baseUrl() + "/authp/tier1/v2");
        registry.add("schema-manager.webhooks.initial-backoff", () -> "10ms");
        registry.add("schema-manager.webhooks.read-timeout", () -> "2s");
    }

    @BeforeEach
    void stubDefaults() {
        FusekiStore.clear();
        STUB.reset();
        String empty = "{\"items\":[],\"page\":0,\"pageSize\":20,\"total\":0,\"totalPages\":0}";
        STUB.on("POST", "/v1/vocabularies/searches", StubServer.Answer.json(200, empty));
        STUB.on("POST", "/v1/external-vocabulary/searches", StubServer.Answer.json(200, empty));
        STUB.on(
                "GET",
                "/idp/tier1/v2/participants",
                StubServer.Answer.json(
                        200,
                        "{\"items\":[{\"id\":\"" + PROVIDER_ONE + "\",\"contactEmail\":\"provider-one@simpl.local\"},"
                                + "{\"id\":\"" + CONSUMER + "\",\"contactEmail\":\"consumer@simpl.local\"},"
                                + "{\"id\":\"not-a-uuid\",\"contactEmail\":\"x@simpl.local\"}],"
                                + "\"next\":null,\"total\":3}"));
        STUB.on(
                "GET",
                "/authp/tier1/v2/participants/" + PROVIDER_ONE + "/identityAttributes",
                StubServer.Answer.json(200, "[{\"code\":\"DATA_PROVIDER\",\"enabled\":true}]"));
        STUB.on(
                "GET",
                "/authp/tier1/v2/participants/" + CONSUMER + "/identityAttributes",
                StubServer.Answer.json(200, "[{\"code\":\"CONSUMER\",\"enabled\":true}]"));
        STUB.on("POST", "/notify/", StubServer.Answer.json(200, "{}"));
    }

    @AfterAll
    static void noop() {
        // the stub server and the container live for the whole run
    }

    protected static JwtRequestPostProcessor admin() {
        return jwt().authorities(new SimpleGrantedAuthority("GA_SCHEMA_ADMIN"));
    }

    protected static JwtRequestPostProcessor viewer() {
        return jwt().authorities(new SimpleGrantedAuthority("GA_SCHEMA_VIEWER"));
    }

    protected static JwtRequestPostProcessor noRole() {
        return jwt().authorities(new SimpleGrantedAuthority("SOMETHING_ELSE"));
    }

    /** A schema name that no other test uses (PascalCase). */
    protected static String uniqueName(String prefix) {
        return prefix + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    protected static MockMultipartFile ttl(String content) {
        return ttl("schema.ttl", content);
    }

    protected static MockMultipartFile ttl(String fileName, String content) {
        return new MockMultipartFile("schemaFile", fileName, "text/turtle", content.getBytes(StandardCharsets.UTF_8));
    }

    protected static MockMultipartHttpServletRequestBuilder createRequest(
            String name, String schemaType, String resourceType, MockMultipartFile file) {
        MockMultipartHttpServletRequestBuilder request =
                MockMvcRequestBuilders.multipart("/schemas").file(file);
        request.param("name", name).param("title", "Title of " + name).param("description", "Description");
        if (schemaType != null) {
            request.param("schemaType", schemaType);
        }
        if (resourceType != null) {
            request.param("resourceType", resourceType);
        }
        return request;
    }

    protected static MockMultipartHttpServletRequestBuilder versionRequest(
            String name, String changelog, MockMultipartFile file) {
        MockMultipartHttpServletRequestBuilder request = MockMvcRequestBuilders.multipart(
                        "/schemas/" + name + "/versions")
                .file(file);
        if (changelog != null) {
            request.param("changelog", changelog);
        }
        return request;
    }
}

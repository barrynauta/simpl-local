package eu.europa.ec.simpl.schemamanager.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import eu.europa.ec.simpl.schemamanager.support.Fixtures;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.actuate.health.Status;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** The store cannot be reached at all (stack.sh store-down-up): every operation answers 503, none 500. */
@SpringBootTest(
        properties = {
            "schema-manager.store.url=http://127.0.0.1:1/schemas",
            "schema-manager.store.connect-timeout=500ms",
            "schema-manager.vocabulary.base-url=http://127.0.0.1:1/v1"
        })
@AutoConfigureMockMvc
class StoreDownIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    @Qualifier("storeHealthIndicator")
    private HealthIndicator storeHealth;

    private static void expect503(ResultActions result) throws Exception {
        result.andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:serviceUnavailable"))
                .andExpect(jsonPath("$.detail").value("The schema store is not available. Please try again later."));
    }

    @Test
    void everyOperationAnswers503() throws Exception {
        var admin = jwt().authorities(new SimpleGrantedAuthority("GA_SCHEMA_ADMIN"));
        MockMultipartFile file = new MockMultipartFile(
                "schemaFile",
                "a.ttl",
                "text/turtle",
                Fixtures.resource("Data", "x").getBytes(StandardCharsets.UTF_8));
        expect503(mvc.perform(get("/schemas").with(admin)));
        expect503(mvc.perform(get("/schemas/Abc").with(admin)));
        expect503(mvc.perform(get("/schemas/Abc/1").with(admin)));
        expect503(mvc.perform(get("/schemas/Abc/versions").with(admin)));
        expect503(mvc.perform(multipart("/schemas")
                .file(file)
                .param("name", "StoreDown")
                .param("title", "t")
                .param("description", "d")
                .param("resourceType", "Data")
                .with(admin)));
        expect503(mvc.perform(multipart("/schemas/StoreDown/versions")
                .file(file)
                .param("changelog", "c")
                .with(admin)));
        expect503(mvc.perform(patch("/schemas/StoreDown")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"REVOKED\"}")
                .with(admin)));
        expect503(mvc.perform(get("/webhooks").with(admin)));
        expect503(mvc.perform(post("/webhooks")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetUrl\":\"http://x.example/h\",\"events\":[\"SchemaRevoked\"]}")
                .with(admin)));
        expect503(mvc.perform(
                delete("/webhooks/0b7d4b0e-1c2a-4c55-9f0e-6a1d2f3e4a01").with(admin)));
        assertThat(storeHealth.health().getStatus()).isEqualTo(Status.DOWN);
    }
}

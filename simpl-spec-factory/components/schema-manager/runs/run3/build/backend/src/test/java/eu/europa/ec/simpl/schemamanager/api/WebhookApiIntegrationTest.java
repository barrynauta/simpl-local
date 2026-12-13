package eu.europa.ec.simpl.schemamanager.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.schemamanager.support.Fixtures;
import eu.europa.ec.simpl.schemamanager.support.IntegrationTestBase;
import eu.europa.ec.simpl.schemamanager.support.StubServer;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class WebhookApiIntegrationTest extends IntegrationTestBase {

    @Autowired
    private ObjectMapper json;

    private String subscribe(String targetUrl, String events) throws Exception {
        String body = mvc.perform(post("/webhooks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetUrl\":\"" + targetUrl + "\",\"events\":" + events + "}")
                        .with(noRole()))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return json.readTree(body).get("webhookId").asText();
    }

    @Test
    void subscribeListAndDelete() throws Exception {
        String id = subscribe(STUB.baseUrl() + "/hook-a", "[\"SchemaPublished\"]");
        mvc.perform(post("/webhooks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetUrl\":\""
                                + STUB.baseUrl().toUpperCase().replace("HTTP", "http")
                                + "/hook-a\",\"events\":[\"SchemaPublished\"]}")
                        .with(noRole()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Webhook with the same targetUrl and events already exists."));
        mvc.perform(get("/webhooks").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].webhookId").value(id))
                .andExpect(jsonPath("$[0].events[0]").value("SchemaPublished"));
        mvc.perform(get("/webhooks").with(viewer())).andExpect(status().isForbidden());
        mvc.perform(delete("/webhooks/" + id).with(noRole())).andExpect(status().isForbidden());
        mvc.perform(delete("/webhooks/" + id).with(admin())).andExpect(status().isNoContent());
        mvc.perform(delete("/webhooks/" + id).with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:notFound"));
        mvc.perform(delete("/webhooks/not-a-uuid").with(admin())).andExpect(status().isNotFound());
        mvc.perform(post("/webhooks").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requestValidation() throws Exception {
        String[][] cases = {
            {"{\"targetUrl\":\"ftp://x.example/hook\",\"events\":[\"SchemaPublished\"]}", "400"},
            {"{\"targetUrl\":\"not a url\",\"events\":[\"SchemaPublished\"]}", "400"},
            {"{\"targetUrl\":\"http:///nohost\",\"events\":[\"SchemaPublished\"]}", "400"},
            {"{\"targetUrl\":42,\"events\":[\"SchemaPublished\"]}", "400"},
            {"{\"targetUrl\":\"http://x.example/hook\",\"events\":[]}", "400"},
            {"{\"targetUrl\":\"http://x.example/hook\"}", "400"},
            {"{\"targetUrl\":\"http://x.example/hook\",\"events\":[\"SchemaPublished\",\"SchemaPublished\"]}", "400"},
            {"{\"targetUrl\":\"http://x.example/hook\",\"events\":[\"SchemaDeleted\"]}", "406"},
            {"[1,2]", "400"},
            {"{broken", "400"},
        };
        for (String[] c : cases) {
            mvc.perform(post("/webhooks")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(c[0])
                            .with(noRole()))
                    .andExpect(status().is(Integer.parseInt(c[1])));
        }
        mvc.perform(post("/webhooks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetUrl\":\"http://x.example/hook\",\"events\":[\"SchemaDeleted\"]}")
                        .with(noRole()))
                .andExpect(jsonPath("$.detail")
                        .value("'SchemaDeleted' is not a valid event type. Valid event types are: SchemaPublished,"
                                + " SchemaRevoked"));
        mvc.perform(post("/webhooks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetUrl\":\"ftp://x.example/hook\",\"events\":[\"SchemaPublished\"]}")
                        .with(noRole()))
                .andExpect(jsonPath("$.detail").value("The targetUrl is invalid or malformed."));
    }

    @Test
    void eventsAreDeliveredWithRetriesAndFailingSubscriptionDoesNotChangeTheAnswer() throws Exception {
        STUB.on("POST", "/hook-ok", StubServer.Answer.json(200, "{}"));
        STUB.on("POST", "/hook-broken", StubServer.Answer.json(500, "{}"));
        subscribe(STUB.baseUrl() + "/hook-ok", "[\"SchemaPublished\",\"SchemaRevoked\"]");
        subscribe(STUB.baseUrl() + "/hook-broken", "[\"SchemaPublished\"]");
        STUB.failFirst("POST", "/hook-ok", 2);

        String name = uniqueName("Events");
        mvc.perform(createRequest(name, null, "Infrastructure", ttl(Fixtures.resource("Infrastructure", "x")))
                        .with(admin()))
                .andExpect(status().isCreated());
        // Synchronous delivery (D24): by the time the answer is there, the attempts are done.
        assertThat(STUB.requests("POST", "/hook-ok")).hasSize(3);
        assertThat(STUB.requests("POST", "/hook-broken")).hasSize(3);
        JsonNode event = json.readTree(STUB.requests("POST", "/hook-ok").get(2).body());
        assertThat(event.get("eventType").asText()).isEqualTo("SchemaPublished");
        assertThat(event.at("/data/schema/name").asText()).isEqualTo(name);
        assertThat(event.at("/data/schema/uri").asText()).isEqualTo("http://localhost/schemas/" + name);
        assertThat(event.at("/data/schema/resourceType").asText()).isEqualTo("Infrastructure");
        assertThat(event.at("/data/version/uri").asText()).isEqualTo("http://localhost/schemas/" + name + "/1");
        assertThat(event.at("/data/version/version").asText()).isEqualTo("1");

        mvc.perform(patch("/schemas/" + name)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REVOKED\"}")
                        .with(admin()))
                .andExpect(status().isOk());
        List<StubServer.Recorded> ok = STUB.requests("POST", "/hook-ok");
        JsonNode revoked = json.readTree(ok.get(ok.size() - 1).body());
        assertThat(revoked.get("eventType").asText()).isEqualTo("SchemaRevoked");
        assertThat(revoked.at("/data/version/created").asText())
                .isEqualTo(event.at("/data/version/created").asText());
        assertThat(STUB.requests("POST", "/hook-broken")).hasSize(3);
    }
}

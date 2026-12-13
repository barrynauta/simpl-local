package eu.europa.ec.simpl.schemamanager.api;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import eu.europa.ec.simpl.schemamanager.domain.StoreUnavailableException;
import eu.europa.ec.simpl.schemamanager.store.StoreClient;
import eu.europa.ec.simpl.schemamanager.support.Fixtures;
import eu.europa.ec.simpl.schemamanager.support.IntegrationTestBase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/** The store fails in the middle of an operation: after the reads, at the write. The answer is 503. */
class StoreFailureIntegrationTest extends IntegrationTestBase {

    @MockitoSpyBean
    private StoreClient store;

    @AfterEach
    void restore() {
        doCallRealMethod().when(store).update(anyString());
    }

    @Test
    void writeFailureAfterSuccessfulChecksGives503() throws Exception {
        String name = uniqueName("MidOp");
        mvc.perform(createRequest(name, null, "Data", ttl(Fixtures.resource("Data", "x")))
                        .with(admin()))
                .andExpect(status().isCreated());
        doThrow(new StoreUnavailableException(new RuntimeException("connection reset")))
                .when(store)
                .update(anyString());
        mvc.perform(createRequest(uniqueName("MidOp"), null, "Data", ttl(Fixtures.resource("Data", "x")))
                        .with(admin()))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:serviceUnavailable"));
        mvc.perform(versionRequest(name, "c", ttl(Fixtures.resource("Data", "y")))
                        .with(admin()))
                .andExpect(status().isServiceUnavailable());
        mvc.perform(patch("/schemas/" + name)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REVOKED\"}")
                        .with(admin()))
                .andExpect(status().isServiceUnavailable());
        mvc.perform(post("/webhooks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetUrl\":\"http://x.example/h\",\"events\":[\"SchemaRevoked\"]}")
                        .with(noRole()))
                .andExpect(status().isServiceUnavailable());
        // Reads still work, and the failed writes left nothing behind.
        mvc.perform(get("/schemas").with(viewer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.metadata[0].status").value("PUBLISHED"));
    }
}

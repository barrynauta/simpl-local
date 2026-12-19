package eu.simpl.contract.manager.it;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

/** With the store stopped in the middle of operation every call answers the defined 500 problem (D27). */
class StoreDownIT extends CmIntegrationTest {

    @Test
    void storeStoppedMidOperationGives500() throws Exception {
        String n = id("p");
        String agreement = providerCreated(n, CONSUMER, "a");
        details(n).andExpect(status().isOk());
        POSTGRES.getDockerClient().pauseContainerCmd(POSTGRES.getContainerId()).exec();
        try {
            details(n)
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:internalServerError"))
                    .andExpect(jsonPath("$.detail").exists());
            connectorPost(
                            "/credentials/agreements/" + uuid() + "/definitions/def-1/create",
                            createBody(id("p"), CONSUMER, "a"))
                    .andExpect(status().isInternalServerError());
            call(get(API + "/agreements/" + agreement), key(CONNECTOR), null)
                    .andExpect(status().isInternalServerError());
            mvc.perform(get("/health")).andExpect(status().isServiceUnavailable());
        } finally {
            POSTGRES.getDockerClient()
                    .unpauseContainerCmd(POSTGRES.getContainerId())
                    .exec();
        }
        details(n).andExpect(status().isOk());
    }
}

package eu.simpl.contract.manager.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The store fails while the service runs (D27): 500 with a problem body, health down, recovery afterwards. */
class StoreFailureIT extends AbstractIT {

    @Test
    void storeFailureMidOperation() {
        String id = consumerOffer(UUID.randomUUID(), "asset-" + UUID.randomUUID());
        var docker = Infrastructure.POSTGRES.getDockerClient();
        docker.pauseContainerCmd(Infrastructure.POSTGRES.getContainerId()).exec();
        try {
            Http.Response list = http.get(BASE + "/usageContracts")
                    .bearer(TestTokens.reader())
                    .send();
            assertThat(list.status()).isEqualTo(500);
            assertThat(list.header("Content-Type")).startsWith("application/problem+json");
            assertThat(list.field("detail")).isEqualTo("The data store is unavailable");
            Http.Response write = http.post(BASE + "/usageContracts/" + id + "/actions")
                    .bearer(TestTokens.writer())
                    .json(Map.of("action", "SUSPEND", "reason", "x"))
                    .send();
            assertThat(write.status()).isEqualTo(500);
            assertThat(http.get("/health").send().status()).isEqualTo(503);
        } finally {
            docker.unpauseContainerCmd(Infrastructure.POSTGRES.getContainerId()).exec();
        }
        await("recovery", () -> http.get("/health").send().status() == 200);
        assertThat(details(id).status()).isEqualTo(200);
    }
}

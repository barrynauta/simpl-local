package eu.europa.ec.simpl.schemamanager.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.europa.ec.simpl.schemamanager.support.StubHttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

/** Reading Providers from the Identity and Authentication Provider stubs (D25, D41). */
class HttpParticipantDirectoryTest {

    @Test
    void readsPagesAndSkipsBadEntries() throws Exception {
        try (StubHttpServer stub = new StubHttpServer()) {
            stub.on(
                            "/participants",
                            r -> StubHttpServer.Answer.json(
                                    r.query().contains("page=0")
                                            ? "{\"content\":[{\"id\":\"p1\",\"contactEmail\":\"p1@example.org\"},"
                                                    + "{\"id\":\"bad id/..\",\"contactEmail\":\"x@example.org\"},"
                                                    + "{\"id\":\"p2\",\"contactEmail\":\"not-an-email\"}],\"totalPages\":2}"
                                            : "{\"content\":[{\"id\":\"p3\",\"contactEmail\":\"p3@example.org\"},"
                                                    + "{\"id\":\"p4\",\"contactEmail\":\"p4@example.org\"}],\"totalPages\":2}"))
                    .on(
                            "/participants/p1/",
                            r -> StubHttpServer.Answer.json("[{\"code\":\"DATA_PROVIDER\",\"enabled\":true}]"))
                    .on("/participants/p3/", r -> new StubHttpServer.Answer(500, "application/json", "{}"))
                    .on(
                            "/participants/p4/",
                            r -> StubHttpServer.Answer.json("[{\"code\":\"APP_PROVIDER\",\"enabled\":true}]"));
            RestClient client = RestClient.builder().baseUrl(stub.baseUrl()).build();
            var directory = new HttpParticipantDirectory(client, client, 3, 10);
            assertThat(directory.providerEmails()).containsExactlyInAnyOrder("p1@example.org", "p4@example.org");
        }
    }

    @Test
    void identityProviderWithoutListFails() throws Exception {
        try (StubHttpServer stub = new StubHttpServer()) {
            stub.on("/participants", r -> StubHttpServer.Answer.json("{\"unexpected\":true}"));
            RestClient client = RestClient.builder().baseUrl(stub.baseUrl()).build();
            assertThatThrownBy(() -> new HttpParticipantDirectory(client, client, 3, 10).providerEmails())
                    .isInstanceOf(IllegalStateException.class);
        }
    }
}

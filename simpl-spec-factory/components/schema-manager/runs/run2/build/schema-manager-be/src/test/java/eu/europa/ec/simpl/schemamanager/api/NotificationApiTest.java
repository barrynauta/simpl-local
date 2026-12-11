package eu.europa.ec.simpl.schemamanager.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import eu.europa.ec.simpl.schemamanager.support.ApiTestBase;
import eu.europa.ec.simpl.schemamanager.support.Fixtures;
import eu.europa.ec.simpl.schemamanager.support.TestStubs;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Provider e-mails through Apprise: D25, D41. */
class NotificationApiTest extends ApiTestBase {

    private static List<JsonNode> mails() {
        return TestStubs.requests("/apprise/notify").stream()
                .map(r -> {
                    try {
                        return JSON.readTree(r.body());
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                })
                .toList();
    }

    @Test
    void publishedSchemaIsMailedToProvidersWithAnAddress() {
        createResource("DataOne", "Data");
        await(() -> mails().size() == 2);
        List<JsonNode> mails = mails();
        assertThat(mails).allSatisfy(m -> assertThat(m.path("title").asText()).isEqualTo("SIMPL New Schema Published"));
        assertThat(mails.stream().map(m -> m.path("urls").asText()).toList())
                .anySatisfy(u -> assertThat(u).contains("provider1%40example.org"))
                .anySatisfy(u -> assertThat(u).contains("provider3%40example.org"))
                .noneSatisfy(u -> assertThat(u).contains("consumer1"));
        String body = mails.get(0).path("body").asText();
        assertThat(body)
                .contains("Name: DataOne\n")
                .contains("Title: DataOne title\n")
                .contains("Version: 1\n")
                .contains("Description: DataOne description\n")
                .contains("Resource Type: Data\n")
                .contains("Event occurrence date: ")
                .contains("Follow-up actions: ");
    }

    @Test
    void versionRevokeAndRevokedOnCreate() {
        createResource("DataOne", "Data");
        await(() -> mails().size() == 2);
        newVersion("DataOne", null, Fixtures.offering("Data"), "Changed");
        await(() -> mails().size() == 4);
        assertThat(mails().get(3).path("title").asText()).isEqualTo("SIMPL New Schema Version Published");
        assertThat(mails().get(3).path("body").asText()).contains("Changelog: Changed\n");
        revoke("DataOne", null);
        await(() -> mails().size() == 6);
        assertThat(mails().get(5).path("title").asText()).isEqualTo("SIMPL Schema Revoked");
        assertThat(mails().get(5).path("body").asText()).startsWith("Name: DataOne\nEvent occurrence date: ");

        TestStubs.reset();
        createResource("AppOne", "Application");
        await(() -> mails().size() == 2);
        TestStubs.reset();
        createResource("AppTwo", "Application");
        await(() -> mails().size() == 4);
        List<String> titles =
                mails().stream().map(m -> m.path("title").asText()).toList();
        assertThat(titles.subList(0, 2)).containsOnly("SIMPL New Schema Published");
        assertThat(titles.subList(2, 4)).containsOnly("SIMPL Schema Revoked");
    }

    @Test
    void searchSchemasSendNoMail() throws InterruptedException {
        createSearch("SearchOne");
        Thread.sleep(500);
        assertThat(mails()).isEmpty();
    }
}

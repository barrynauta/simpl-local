package eu.europa.ec.simpl.schemamanager.support;

import eu.europa.ec.simpl.schemamanager.config.SchemaManagerProperties;
import java.time.Duration;

/** Settings for unit tests, with the defaults of application.yml and the given service URLs. */
public final class TestProperties {

    private TestProperties() {}

    public static SchemaManagerProperties with(String stubBaseUrl, String storeUrl, int maxFailures, boolean notify) {
        return new SchemaManagerProperties(
                new SchemaManagerProperties.Store(
                        storeUrl,
                        FusekiStore.USER,
                        FusekiStore.PASSWORD,
                        Duration.ofSeconds(2),
                        Duration.ofSeconds(10)),
                new SchemaManagerProperties.Vocabulary(
                        stubBaseUrl + "/v1",
                        "https://authority.example/vocabulary-manager",
                        Duration.ofSeconds(2),
                        Duration.ofSeconds(5)),
                new SchemaManagerProperties.Webhooks(
                        Duration.ofSeconds(1), Duration.ofSeconds(2), 3, Duration.ofMillis(5), 1.5, maxFailures),
                new SchemaManagerProperties.Notification(
                        notify,
                        stubBaseUrl + "/idp/tier1/v2",
                        stubBaseUrl + "/authp/tier1/v2",
                        notify,
                        stubBaseUrl,
                        "mailto://mail:1025?to={recipient}",
                        "Follow up.",
                        2,
                        Duration.ofSeconds(5)),
                new SchemaManagerProperties.Limits(1000, 4000));
    }
}

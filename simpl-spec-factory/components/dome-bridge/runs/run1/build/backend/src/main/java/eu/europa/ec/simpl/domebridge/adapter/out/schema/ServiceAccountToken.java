package eu.europa.ec.simpl.domebridge.adapter.out.schema;

import eu.europa.ec.simpl.domebridge.adapter.out.InternalHttp;
import eu.europa.ec.simpl.domebridge.adapter.out.InternalHttp.Answer;
import eu.europa.ec.simpl.domebridge.application.port.SchemaManager.SchemaManagerException;
import eu.europa.ec.simpl.domebridge.config.SchemaManagerProperties;
import eu.europa.ec.simpl.domebridge.support.ClientCredentials;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** The access token of the Bridge's own service account at the Identity Provider, kept until shortly before it ends. */
@Component
class ServiceAccountToken {

    private static final int OK = 200;
    private static final int MARGIN_SECONDS = 30;

    private final InternalHttp http;
    private final SchemaManagerProperties properties;
    private final JsonMapper json;
    private final Clock clock;
    private String current;
    private Instant usableUntil = Instant.MIN;

    ServiceAccountToken(InternalHttp http, SchemaManagerProperties properties, JsonMapper json, Clock clock) {
        this.http = http;
        this.properties = properties;
        this.json = json;
        this.clock = clock;
    }

    /**
     * A token that is still valid.
     *
     * @throws SchemaManagerException when the Identity Provider gives none
     */
    synchronized String get() {
        if (clock.instant().isAfter(usableUntil)) {
            Answer answer = http.send(
                    "POST",
                    properties.tokenUrl(),
                    Map.of(
                            "Content-Type",
                            ClientCredentials.MEDIA_TYPE,
                            "Authorization",
                            ClientCredentials.basic(properties.clientId(), properties.clientSecret())),
                    ClientCredentials.CLIENT_CREDENTIALS);
            if (answer.status() != OK) {
                throw new SchemaManagerException("the Identity Provider answered " + answer.status(), null);
            }
            keep(answer.body());
        }
        return current;
    }

    private void keep(String body) {
        try {
            JsonNode token = json.readTree(body);
            current = token.path("access_token").stringValue();
            usableUntil = clock.instant().plusSeconds(token.path("expires_in").asLong(0) - MARGIN_SECONDS);
        } catch (JacksonException e) {
            throw new SchemaManagerException("the Identity Provider gave no readable token", e);
        }
    }
}

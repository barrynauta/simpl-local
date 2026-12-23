package eu.europa.ec.simpl.domebridge.adapter.out.openbao;

import eu.europa.ec.simpl.domebridge.adapter.out.InternalHttp;
import eu.europa.ec.simpl.domebridge.adapter.out.InternalHttp.Answer;
import eu.europa.ec.simpl.domebridge.adapter.out.InternalHttp.NoAnswerException;
import eu.europa.ec.simpl.domebridge.application.port.SecretStore;
import eu.europa.ec.simpl.domebridge.config.OpenBaoProperties;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Reads and deletes credential secrets in the KV version 2 engine of OpenBao, under a fixed path prefix (D5). */
@Component
class OpenBaoSecretStore implements SecretStore {

    private static final int OK = 200;
    private static final int NO_CONTENT = 204;
    private static final int NOT_FOUND = 404;

    private final InternalHttp http;
    private final OpenBaoProperties properties;
    private final JsonMapper json;

    OpenBaoSecretStore(InternalHttp http, OpenBaoProperties properties, JsonMapper json) {
        this.http = http;
        this.properties = properties;
        this.json = json;
    }

    @Override
    public Optional<Map<String, String>> read(String name) {
        Answer answer = send("GET", "data", name);
        if (answer.status() == NOT_FOUND) {
            return Optional.empty();
        }
        if (answer.status() != OK) {
            throw new SecretStoreException("OpenBao answered " + answer.status() + " to a read", null);
        }
        try {
            Map<String, String> content = new HashMap<>();
            for (Map.Entry<String, JsonNode> entry :
                    json.readTree(answer.body()).path("data").path("data").properties()) {
                if (entry.getValue().isString()) {
                    content.put(entry.getKey(), entry.getValue().stringValue());
                }
            }
            return Optional.of(content);
        } catch (JacksonException e) {
            throw new SecretStoreException("OpenBao gave an answer that is not JSON", null);
        }
    }

    @Override
    public void delete(String name) {
        int status = send("DELETE", "metadata", name).status();
        if (status != NO_CONTENT && status != OK && status != NOT_FOUND) {
            throw new SecretStoreException("OpenBao answered " + status + " to a delete", null);
        }
    }

    private Answer send(String method, String kind, String name) {
        URI uri = URI.create(
                properties.url() + "/v1/" + properties.mount() + "/" + kind + "/" + properties.pathPrefix() + name);
        try {
            return http.send(method, uri, Map.of("X-Vault-Token", properties.token()), null);
        } catch (NoAnswerException e) {
            throw new SecretStoreException("OpenBao gave no answer", e);
        }
    }
}

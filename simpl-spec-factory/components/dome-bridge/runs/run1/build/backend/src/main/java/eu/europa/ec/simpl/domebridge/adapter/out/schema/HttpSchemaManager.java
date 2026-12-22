package eu.europa.ec.simpl.domebridge.adapter.out.schema;

import eu.europa.ec.simpl.domebridge.adapter.out.InternalHttp;
import eu.europa.ec.simpl.domebridge.adapter.out.InternalHttp.Answer;
import eu.europa.ec.simpl.domebridge.adapter.out.InternalHttp.NoAnswerException;
import eu.europa.ec.simpl.domebridge.application.port.SchemaManager;
import eu.europa.ec.simpl.domebridge.config.SchemaManagerProperties;
import eu.europa.ec.simpl.domebridge.domain.DomeSchema;
import eu.europa.ec.simpl.domebridge.domain.DomeSchemaType;
import eu.europa.ec.simpl.domebridge.support.TraceContext;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** Calls getSchemaByType and loadSchema of the Schema Manager; every answer but a readable 200 is a failure (D13). */
@Component
class HttpSchemaManager implements SchemaManager {

    private static final int OK = 200;
    private static final String JSON = "application/json";

    private final InternalHttp http;
    private final ServiceAccountToken token;
    private final SchemaManagerProperties properties;
    private final JsonMapper json;

    HttpSchemaManager(
            InternalHttp http, ServiceAccountToken token, SchemaManagerProperties properties, JsonMapper json) {
        this.http = http;
        this.token = token;
        this.properties = properties;
        this.json = json;
    }

    @Override
    public DomeSchema read(DomeSchemaType type) {
        return call(type, "GET", "/schemas?type=" + type, null);
    }

    @Override
    public DomeSchema load(DomeSchema schema) {
        return call(schema.type(), "POST", "/schemas", json.writeValueAsString(schema));
    }

    private DomeSchema call(DomeSchemaType type, String method, String path, String body) {
        try {
            Map<String, String> headers = new HashMap<>(Map.of(
                    "Authorization",
                    "Bearer " + token.get(),
                    "Accept",
                    JSON,
                    TraceContext.HEADER,
                    TraceContext.outgoing()));
            if (body != null) {
                headers.put("Content-Type", JSON);
            }
            Answer answer = http.send(method, URI.create(properties.baseUrl() + path), headers, body);
            if (answer.status() != OK) {
                throw new SchemaManagerException("the Schema Manager answered " + answer.status(), null);
            }
            return requireUsable(type, json.readValue(answer.body(), DomeSchema.class));
        } catch (NoAnswerException e) {
            throw new SchemaManagerException(e.getMessage(), e);
        } catch (JacksonException e) {
            throw new SchemaManagerException("the Schema Manager gave an unreadable schema", e);
        }
    }

    private static DomeSchema requireUsable(DomeSchemaType type, DomeSchema schema) {
        boolean usable = schema != null
                && schema.type() == type
                && schema.version() != null
                && schema.fields() != null
                && schema.fields().stream()
                        .allMatch(field -> field != null && field.name() != null && field.type() != null);
        if (!usable) {
            throw new SchemaManagerException("the Schema Manager gave an incomplete schema", null);
        }
        return schema;
    }
}

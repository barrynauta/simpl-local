package eu.simpl.contract.common.web;

import java.util.List;
import java.util.Set;
import org.springframework.http.MediaType;

/**
 * One live operation: method, path template, who may call it, its body kind, what it produces and its
 * body limit. The gate answers the checks of D60 (API-X01) from this table.
 */
public record Route(
        String method,
        String template,
        String operationId,
        Access access,
        Set<String> apiKeys,
        BodyKind body,
        List<MediaType> produces,
        long maxBodyBytes) {

    public static final long JSON_LIMIT = 2L * 1024 * 1024;

    public enum Access {
        API_KEY,
        USER_READ,
        USER_WRITE
    }

    public enum BodyKind {
        NONE,
        JSON,
        MULTIPART
    }

    public static Route key(String method, String template, String operationId, Set<String> keys, BodyKind body) {
        return new Route(
                method,
                template,
                operationId,
                Access.API_KEY,
                keys,
                body,
                List.of(MediaType.APPLICATION_JSON),
                JSON_LIMIT);
    }

    public static Route user(String method, String template, String operationId, Access access, BodyKind body) {
        return new Route(
                method, template, operationId, access, Set.of(), body, List.of(MediaType.APPLICATION_JSON), JSON_LIMIT);
    }

    public Route withProduces(List<MediaType> types) {
        return new Route(method, template, operationId, access, apiKeys, body, types, maxBodyBytes);
    }

    public Route withMaxBody(long bytes) {
        return new Route(method, template, operationId, access, apiKeys, body, produces, bytes);
    }
}

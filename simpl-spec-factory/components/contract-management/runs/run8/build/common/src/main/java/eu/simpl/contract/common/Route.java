package eu.simpl.contract.common;

import java.util.List;
import java.util.Set;
import org.springframework.http.MediaType;

/**
 * One operation of the published contract: the gate (D60, API-X01) checks a request against it.
 *
 * @param method HTTP method
 * @param template path template, for example /contract/v1/usageContracts/{id}
 * @param operationId operation id for logs
 * @param access who may call
 * @param keys API key names allowed when access is KEY
 * @param body request body kind
 * @param produces media types of the answer
 * @param query allowed query parameters
 * @param maxBody maximum request size in bytes
 */
public record Route(
        String method,
        String template,
        String operationId,
        Access access,
        Set<String> keys,
        BodyKind body,
        List<MediaType> produces,
        Set<String> query,
        long maxBody) {

    /** JSON bodies up to 2 MiB (D31). */
    public static final long JSON_LIMIT = 2L * 1024 * 1024;

    public static Route of(String method, String template, String operationId, Access access, BodyKind body) {
        return new Route(
                method,
                template,
                operationId,
                access,
                Set.of(),
                body,
                List.of(MediaType.APPLICATION_JSON),
                Set.of(),
                JSON_LIMIT);
    }

    public Route keys(String... names) {
        return new Route(method, template, operationId, access, Set.of(names), body, produces, query, maxBody);
    }

    public Route query(String... names) {
        return new Route(method, template, operationId, access, keys, body, produces, Set.of(names), maxBody);
    }

    public Route produces(MediaType... types) {
        return new Route(method, template, operationId, access, keys, body, List.of(types), query, maxBody);
    }

    public Route maxBody(long bytes) {
        return new Route(method, template, operationId, access, keys, body, produces, query, bytes);
    }

    /**
     * Matches a raw request path against the template.
     *
     * @param path the request path
     * @return true when every segment matches
     */
    public boolean matchesPath(String path) {
        String[] want = template.split("/", -1);
        String[] got = path.split("/", -1);
        if (want.length != got.length) {
            return false;
        }
        for (int i = 0; i < want.length; i++) {
            boolean variable = want[i].startsWith("{");
            if (variable ? got[i].isEmpty() : !want[i].equals(got[i])) {
                return false;
            }
        }
        return true;
    }
}

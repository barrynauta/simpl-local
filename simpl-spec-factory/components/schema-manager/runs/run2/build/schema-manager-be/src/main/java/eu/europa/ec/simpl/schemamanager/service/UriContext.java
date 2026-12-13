package eu.europa.ec.simpl.schemamanager.service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Builds absolute URIs from the request (D15): {scheme and host of the request}{context path}.
 *
 * @param baseUrl scheme, host and context path, for example http://localhost:8296/v1
 */
public record UriContext(String baseUrl) {

    /**
     * @param name schema name
     * @return the URI of the schema
     */
    public String schemaUri(String name) {
        return baseUrl + "/schemas/" + encode(name);
    }

    /**
     * @param name schema name
     * @param version version
     * @return the version URI: {base}/schemas/{name}/{version}, without a query string
     */
    public String versionUri(String name, String version) {
        return schemaUri(name) + "/" + encode(version);
    }

    private static String encode(String segment) {
        return URLEncoder.encode(segment, StandardCharsets.UTF_8).replace("+", "%20");
    }
}

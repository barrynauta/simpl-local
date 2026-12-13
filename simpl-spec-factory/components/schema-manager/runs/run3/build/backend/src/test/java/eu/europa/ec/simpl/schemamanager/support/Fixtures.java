package eu.europa.ec.simpl.schemamanager.support;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Schema definition files for the tests. */
public final class Fixtures {

    private Fixtures() {}

    /**
     * A RESOURCE schema that passes the default property check for the resource type.
     *
     * @param type Data, Application or Infrastructure
     * @param note any text, to make two versions differ
     */
    public static String resource(String type, String note) {
        return read("fixtures/resource-schema.ttl.template")
                .replace("@TYPE@", type)
                .replace("@NOTE@", note);
    }

    /** A SEARCH schema with one node shape. */
    public static String search() {
        return read("fixtures/search-schema.ttl");
    }

    public static String read(String resource) {
        try (InputStream in = Fixtures.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalArgumentException("No test resource " + resource);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}

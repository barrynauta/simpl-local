package eu.europa.ec.simpl.schemamanager.support;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Test schema files under src/test/resources/schemas. */
public final class Fixtures {

    private Fixtures() {}

    public static byte[] bytes(String name) {
        try {
            return Files.readAllBytes(Path.of("src", "test", "resources", "schemas", name));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static String text(String name) {
        return new String(bytes(name), StandardCharsets.UTF_8);
    }

    /** @return the offering schema of the given resource type (Data, Application, Infrastructure) */
    public static byte[] offering(String resourceType) {
        return bytes(resourceType.toLowerCase(java.util.Locale.ROOT) + "-offering.ttl");
    }
}

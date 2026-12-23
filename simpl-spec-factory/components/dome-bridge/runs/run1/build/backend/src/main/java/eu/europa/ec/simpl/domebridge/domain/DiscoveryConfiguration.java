package eu.europa.ec.simpl.domebridge.domain;

import java.time.Instant;

/** The DOME discovery configuration of the data space; its existence means discovery is enabled (section 3.1). */
public record DiscoveryConfiguration(
        String environment, int version, String searchSchemaVersion, Instant updatedAt, String updatedBy) {

    /** The first configuration, or one after a removal: version 1 again (D24). */
    public static DiscoveryConfiguration enable(String environment, String schemaVersion, Instant now, String user) {
        return new DiscoveryConfiguration(environment, 1, schemaVersion, now, user);
    }

    /** The same configuration for another environment, one version up. */
    public DiscoveryConfiguration changeEnvironment(String newEnvironment, Instant now, String user) {
        return new DiscoveryConfiguration(newEnvironment, version + 1, searchSchemaVersion, now, user);
    }
}

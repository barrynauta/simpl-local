package eu.europa.ec.simpl.domebridge.application;

import eu.europa.ec.simpl.domebridge.application.port.DiscoveryConfigurationRepository;
import eu.europa.ec.simpl.domebridge.config.DomeProperties;
import eu.europa.ec.simpl.domebridge.domain.DiscoveryConfiguration;
import eu.europa.ec.simpl.domebridge.domain.DomeSchemaType;
import eu.europa.ec.simpl.domebridge.domain.ProblemException;
import eu.europa.ec.simpl.domebridge.domain.ProblemType;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Enables, changes and removes DOME discovery for the data space (BP-DOME.01, BP-DOME.02). */
@Service
public class DiscoveryService {

    /** A stored configuration, and whether the call created it. */
    public record Stored(DiscoveryConfiguration configuration, boolean created) {}

    private final DiscoveryConfigurationRepository configurations;
    private final SchemaService schemas;
    private final DomeProperties properties;
    private final Clock clock;

    public DiscoveryService(
            DiscoveryConfigurationRepository configurations,
            SchemaService schemas,
            DomeProperties properties,
            Clock clock) {
        this.configurations = configurations;
        this.schemas = schemas;
        this.properties = properties;
        this.clock = clock;
    }

    public List<DomeProperties.Environment> environments() {
        return properties.environments();
    }

    public List<String> quickSearchAttributes() {
        return properties.quickSearchAttributes();
    }

    public boolean isEnabled() {
        return configurations.find().isPresent();
    }

    /**
     * The current configuration.
     *
     * @throws ProblemException notFound when discovery is not enabled
     */
    public DiscoveryConfiguration get() {
        return configurations.find().orElseThrow(() -> new ProblemException(ProblemType.NOT_FOUND));
    }

    /**
     * Enables discovery, or changes the environment of the stored configuration.
     *
     * @throws ProblemException versionRequired, versionMismatch, unknownEnvironment or schemaNotLoaded
     */
    public Stored put(String environment, String ifMatch, String user) {
        Optional<DiscoveryConfiguration> stored = configurations.find();
        if (stored.isEmpty()) {
            return new Stored(enable(environment, ifMatch, user), true);
        }
        IfMatch.require(ifMatch, stored.get().version());
        requireDeclared(environment);
        DiscoveryConfiguration changed = stored.get().changeEnvironment(environment, clock.instant(), user);
        IfMatch.requireWritten(configurations.update(changed));
        return new Stored(changed, false);
    }

    /**
     * Removes the configuration; the DOME scope is no longer offered.
     *
     * @throws ProblemException notFound, versionRequired or versionMismatch
     */
    public void remove(String ifMatch) {
        DiscoveryConfiguration stored = get();
        IfMatch.require(ifMatch, stored.version());
        IfMatch.requireWritten(configurations.delete(stored.version()));
    }

    private DiscoveryConfiguration enable(String environment, String ifMatch, String user) {
        if (ifMatch != null) {
            throw new ProblemException(ProblemType.VERSION_MISMATCH);
        }
        requireDeclared(environment);
        String schemaVersion = schemas.load(DomeSchemaType.DOME_SEARCH).version();
        DiscoveryConfiguration enabled =
                DiscoveryConfiguration.enable(environment, schemaVersion, clock.instant(), user);
        if (!configurations.insert(enabled)) {
            throw new ProblemException(ProblemType.VERSION_REQUIRED, "Another call enabled discovery first");
        }
        return enabled;
    }

    private void requireDeclared(String environment) {
        if (properties.environment(environment).isEmpty()) {
            throw new ProblemException(ProblemType.UNKNOWN_ENVIRONMENT);
        }
    }
}

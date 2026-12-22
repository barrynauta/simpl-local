package eu.europa.ec.simpl.domebridge.application.port;

import eu.europa.ec.simpl.domebridge.domain.DiscoveryConfiguration;
import java.util.Optional;

/** Store of the one discovery configuration of the data space (AD-03). */
public interface DiscoveryConfigurationRepository {

    Optional<DiscoveryConfiguration> find();

    /** Stores the first configuration; false when one exists. */
    boolean insert(DiscoveryConfiguration configuration);

    /** Stores the next version; false when the version before it is no longer the stored one. */
    boolean update(DiscoveryConfiguration configuration);

    /** Removes the configuration; false when the stored version is another one. */
    boolean delete(int version);
}

package eu.europa.ec.simpl.domebridge.application.port;

import java.util.Map;
import java.util.Optional;

/** The secret store that holds the DOME credentials (AD-08). */
public interface SecretStore {

    /**
     * Reads a credential secret; empty when there is no secret with that name.
     *
     * @throws SecretStoreException when the store does not answer or refuses
     */
    Optional<Map<String, String>> read(String name);

    /**
     * Deletes a credential secret; a secret that is already gone counts as deleted.
     *
     * @throws SecretStoreException when the store does not answer or refuses
     */
    void delete(String name);

    /** The secret store did not answer, or refused. */
    class SecretStoreException extends RuntimeException {
        public SecretStoreException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
